package com.family.finance.service.futures;

import static com.family.finance.service.futures.FuturesRoll.*;
import static com.family.finance.service.futures.FuturesRollCalculator.*;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.family.finance.domain.account.Account;
import com.family.finance.domain.account.AccountType;
import com.family.finance.domain.period.Period;
import com.family.finance.domain.snapshot.PeriodSnapshot;
import com.family.finance.domain.transfer.Transfer;
import com.family.finance.repository.AccountMapper;
import com.family.finance.repository.FuturesRollMapper;
import com.family.finance.repository.FuturesRollMapper.EquityProgress;
import com.family.finance.repository.PeriodMapper;
import com.family.finance.repository.SnapshotMapper;
import com.family.finance.repository.TransferMapper;
import com.family.finance.service.EntryService;
import com.family.finance.service.futures.FuturesEquityService.OpeningBasis;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Isolation;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.UnaryOperator;
import java.util.stream.Stream;

@Service
@RequiredArgsConstructor
public class FuturesRollService {
    private static final BigDecimal ZERO = BigDecimal.ZERO;
    private final AccountMapper accounts;
    private final FuturesRollMapper books;
    private final TransferMapper transfers;
    private final PeriodMapper periods;
    private final SnapshotMapper snapshots;
    private final EntryService entry;
    private final FuturesRollMarket market;
    private final ObjectMapper json;
    private final FuturesEquityService equityService;

    public record GroupView(Group group, List<Position> positions, Profit daily, Profit monthly, Profit all,
                            RollStatus rollStatus, String reminder, List<Quote> candidates) {}
    public record Funding(long id, LocalDate date, BigDecimal amount, boolean dated, boolean opening) {}
    public record SetupOffer(Product product, Cycle cycle, String contract, BigDecimal settlement) {}
    public record SetupView(BigDecimal latestSettlement, LocalDate quoteDate, BigDecimal profitPerLot) {}
    private record SetupQuote(LocalDate date, BigDecimal settlement) {}
    private record Adoption(BigDecimal anchorNotional, String problem) {}
    public record View(Account account, Book book, long revision, Period period, BigDecimal balance,
                       List<Account> sources, List<Funding> funding, List<GroupView> groups,
                       LocalDate date, LocalDate marketDate, Mode mode, Profit daily, Profit monthly, Profit all,
                       BrokerDay broker, BigDecimal estimate, BigDecimal difference, BigDecimal notional,
                       BigDecimal margin, BigDecimal available, BigDecimal leverage, boolean brokerFundsCurrent,
                       boolean fundDatesComplete, boolean canAdopt, boolean stale, String risk,
                       EquityProgress valuation, boolean valuationPending, String adoptionProblem,
                       boolean valuationWaitingForQuote, boolean canRefreshOpeningBalance, boolean canConfirmOpeningBalance,
                       SetupView setupView) {
        public BigDecimal fundsUsed() {
            if (!brokerFundsCurrent || broker.margin() == null || broker.equity().signum() <= 0) return null;
            BigDecimal occupied = broker.orderMargin() == null ? broker.margin() : broker.margin().add(broker.orderMargin());
            return occupied.movePointRight(2).divide(broker.equity(), 2, RoundingMode.HALF_UP);
        }
    }

    public static boolean supports(Account account) {
        return "CNY".equals(account.getCurrency()) && account.getArchivedAt() == null && switch (account.getType()) {
            case CASH, STOCK, WEALTH, OTHER, FUTURES -> true;
            default -> false;
        };
    }

    public View view(long family, long accountId, Mode mode) {
        Account account = requireAccount(family, accountId);
        var stored = books.find(family, accountId).orElse(null);
        Book book = stored == null ? Book.empty() : read(stored);
        Period period = periods.findBalancePeriod(family).orElse(null);
        BigDecimal balance = period == null ? null : snapshots.findByPeriodAndAccount(family, period.getId(), accountId)
                .or(() -> snapshots.findLatestBefore(family, accountId, period.getPeriodStart(), 1).stream().findFirst())
                .map(PeriodSnapshot::getEndBalance).orElse(null);
        if (balance == null && period == null) {
            balance = snapshots.findLatestBefore(family, accountId, FuturesRollMarket.today().plusDays(1), 1)
                    .stream().findFirst().map(PeriodSnapshot::getEndBalance).orElse(null);
        }
        var progress = books.progress(family, accountId).orElse(null);
        LocalDate today = FuturesRollMarket.today();
        // Legacy equity is anchored at start; position history can go further back.
        LocalDate start = book.start() == null ? today.minusDays(7) : book.start();
        LocalDate first = firstTradeDate(book).filter(day -> day.isBefore(start)).orElse(start);
        var history = market.load(first, today);
        LocalDate marketDate = history.keySet().stream().max(Comparator.naturalOrder()).orElse(null);
        LocalDate lastTrade = book.groups().stream().flatMap(g -> g.trades().stream()).map(Trade::date)
                .max(Comparator.naturalOrder()).orElse(first);
        LocalDate date = marketDate == null || marketDate.isBefore(lastTrade) ? lastTrade : marketDate;
        var groups = book.groups().stream().map(g -> groupView(book, g, history, first, date, mode)).toList();
        var positions = groups.stream().flatMap(g -> g.positions().stream()).toList();
        Profit daily = groups.stream().map(GroupView::daily).reduce(Profit.empty(), Profit::plus);
        Profit monthly = groups.stream().map(GroupView::monthly).reduce(Profit.empty(), Profit::plus);
        Profit all = groups.stream().map(GroupView::all).reduce(Profit.empty(), Profit::plus);
        var funding = transfers.findCommittedForAccount(family, accountId).stream().map(t -> funding(book, t, accountId)).toList();
        BrokerDay broker = book.brokerDays().stream().max(Comparator.comparing(BrokerDay::date)).orElse(null);
        boolean fundDatesComplete = funding.stream().noneMatch(f -> !f.dated() && !f.opening() && !f.date().isBefore(start));
        LocalDate latestFund = funding.stream().filter(Funding::dated).map(Funding::date)
                .max(Comparator.naturalOrder()).orElse(date);
        LocalDate fundedThrough = latestFund.isAfter(date) ? latestFund : date;
        BigDecimal estimate = estimate(book, history, funding, date, fundedThrough, mode);
        BigDecimal difference = null;
        if (broker != null && broker.wholeAccount() && book.completeCoverage()) {
            BigDecimal onBrokerDate = estimate(book, history, funding, broker.date(), broker.date(), Mode.SETTLEMENT);
            if (onBrokerDate != null) difference = broker.equity().subtract(onBrokerDate)
                    .subtract(broker.missingNetFunding() == null ? ZERO : broker.missingNetFunding());
        }
        BigDecimal notional = knownSum(positions.stream().map(Position::notional));
        boolean brokerCurrent = broker != null && broker.wholeAccount() && broker.date().equals(date)
                && broker.equity().compareTo(balance == null ? ZERO : balance) == 0
                && !broker.date().isBefore(fundedThrough) && mode == Mode.SETTLEMENT;
        BigDecimal margin = brokerCurrent && broker.margin() != null ? broker.margin() : knownSum(positions.stream().map(Position::referenceMargin));
        BigDecimal equity = balance;
        BigDecimal available = brokerCurrent && broker.available() != null ? broker.available()
                : equity == null || margin == null ? null : equity.subtract(margin);
        boolean openingPresent = book.openingTransferId() == null || funding.stream().anyMatch(Funding::opening);
        boolean stale = !positions.isEmpty() && (notional == null || marketDate == null || marketDate.isBefore(today.minusDays(3))
                || progress != null && (progress.valuationDate() == null || progress.valuationDate().isBefore(date)));
        BigDecimal leverage = !stale && openingPresent && notional != null && equity != null && fundedThrough.equals(date)
                && equity.signum() > 0 && (brokerCurrent || fundDatesComplete && all.complete())
                && (brokerCurrent || progress != null && !progress.paused())
                ? notional.divide(equity, 2, RoundingMode.HALF_UP) : null;
        boolean pending = eligible(account) && !book.groups().isEmpty() && (progress == null || progress.paused());
        OpeningBasis basis = pending && progress == null
                ? equityService.openingBasis(family, period, accountId, book, balance) : OpeningBasis.INELIGIBLE;
        boolean waitingForQuote = progress != null && !progress.paused()
                && (progress.valuationDate() == null || "TRADE".equals(progress.priceMode()));
        boolean needsAdoption = broker != null && (!book.adoptedPeriods().containsKey(broker.date()) || pending);
        Adoption adoption = needsAdoption
                ? checkAdoption(account, book, period, broker, funding,
                    broker.date().isBefore(first) ? null : history.get(broker.date()), today)
                : new Adoption(null, null);
        boolean adopt = needsAdoption && adoption.problem() == null;
        var sources = accounts.findAllByFamily(family).stream().filter(a -> a.getId() != accountId && supports(a)).toList();
        return new View(account, book, stored == null ? 0 : stored.revision(), period, balance, sources, funding,
                groups, date, marketDate, mode, daily, monthly, all, broker, estimate, difference, notional, margin,
                available, leverage, brokerCurrent, fundDatesComplete, adopt, stale, risk(book, equity, available, stale),
                progress, pending, adoption.problem(), waitingForQuote, basis == OpeningBasis.FUNDED,
                basis == OpeningBasis.CONFIRM_BALANCE, setupView(book.setup(), history));
    }

    public List<SetupOffer> setupOffers(View view) {
        LocalDate today = FuturesRollMarket.today();
        var history = market.load(today.minusDays(7), today);
        var offers = new ArrayList<SetupOffer>();
        for (Product product : Product.values()) {
            var positions = view.groups().stream().filter(group -> group.group().product() == product)
                    .flatMap(group -> group.positions().stream()).toList();
            for (Cycle cycle : Cycle.values()) offers.add(setupOffer(product, cycle, positions, history, today));
        }
        return List.copyOf(offers);
    }

    private static SetupOffer setupOffer(Product product, Cycle cycle, List<Position> positions,
                                         Map<LocalDate, MarketDay> history, LocalDate today) {
        String contract = positions.stream().map(Position::contract).min(String::compareTo).orElse(null);
        if (contract == null) {
            var choices = FuturesRollMarket.choices(product, today, history).contracts();
            contract = choices.stream()
                    .min(Comparator.comparing(choice -> cycle == Cycle.QUARTER
                            && expiryReference(choice.code()).getMonthValue() % 3 != 0))
                    .orElseThrow(() -> new IllegalArgumentException("暂无可跟踪的合约")).code();
        }
        var quote = latestSettlement(contract, history).orElse(null);
        return new SetupOffer(product, cycle, contract, quote == null ? null : quote.settlement());
    }

    private static Optional<SetupQuote> latestSettlement(String contract, Map<LocalDate, MarketDay> history) {
        LocalDate expiry = expiryReference(contract);
        return history.entrySet().stream()
                .filter(day -> !day.getKey().isAfter(expiry))
                .filter(day -> day.getValue().contracts().containsKey(contract))
                .map(day -> new SetupQuote(day.getKey(),
                        day.getValue().contracts().get(contract).settlement()))
                .filter(quote -> quote.settlement() != null && quote.settlement().signum() > 0)
                .max(Comparator.comparing(SetupQuote::date));
    }

    private static SetupView setupView(Setup setup, Map<LocalDate, MarketDay> history) {
        if (setup == null) return null;
        return latestSettlement(setup.contract(), history).map(quote -> new SetupView(quote.settlement(), quote.date(),
                quote.settlement().subtract(setup.settlement()).multiply(BigDecimal.valueOf(setup.product().multiplier))))
                .orElse(new SetupView(null, null, null));
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void saveSetup(long family, long id, long revision, Product product, Cycle cycle, BigDecimal settlement) {
        if (!eligible(requireAccount(family, id))) throw new IllegalArgumentException("请选择期货账户");
        if (product == null || cycle == null) throw new IllegalArgumentException("请选择标的及目标周期");
        positive(settlement, "结算价");
        edit(family, id, revision, true, book -> {
            Setup previous = book.setup();
            if (previous != null && previous.product() == product && previous.cycle() == cycle) {
                return book.withSetup(new Setup(product, cycle, settlement, previous.contract()));
            }
            LocalDate today = FuturesRollMarket.today();
            var held = book.groups().stream().filter(group -> group.product() == product)
                    .flatMap(group -> calculate(group, Map.of(), today, Mode.SETTLEMENT).positions().stream()).toList();
            var option = setupOffer(product, cycle, held, market.load(today.minusDays(7), today), today);
            return book.withSetup(new Setup(product, cycle, settlement, option.contract()));
        });
    }

    private GroupView groupView(Book book, Group group, Map<LocalDate, MarketDay> history,
                                LocalDate first, LocalDate date, Mode mode) {
        Result result = calculate(group, history, date, mode);
        var day = history.get(date);
        List<Quote> candidates = day == null ? List.of() : day.contracts().values().stream()
                .filter(q -> group.product().accepts(q.contract()) && expiryReference(q.contract()).isAfter(date))
                .filter(q -> result.positions().stream().allMatch(p -> q.contract().compareTo(p.contract()) > 0))
                .sorted(Comparator.comparing((Quote q) -> group.cycle() == Cycle.QUARTER
                        && expiryReference(q.contract()).getMonthValue() % 3 != 0).thenComparing(Quote::contract)).toList();
        RollStatus status = rollStatus(group);
        return new GroupView(group, result.positions(), result.from(date), result.from(date.withDayOfMonth(1)),
                result.from(first), status, reminder(book, group, result, status), candidates);
    }

    private static String reminder(Book book, Group group, Result result, RollStatus status) {
        if (group.plan() == null && result.positions().isEmpty()) return "";
        if (book.remindersPaused()) return "提醒已暂停";
        LocalDate today = FuturesRollMarket.today();
        var plan = group.plan();
        if (plan == null) {
            return result.positions().stream().anyMatch(p -> !expiryReference(p.contract()).isAfter(today))
                    ? "合约可能已到期，请核对平仓或交割" : "尚未安排换月";
        }
        if (status.complete()) return "本次换月已完成";
        if (today.isAfter(plan.deadline())) return "已过截止日，请核对平仓或交割";
        if (!today.isBefore(plan.plannedDate())) return "已到计划日";
        long sessions = plan.sessions().stream().filter(d -> d.isAfter(today)).count();
        if (plan.sessions().isEmpty()) return "已安排 · 截止 " + plan.deadline() + " · 交易日历待核实";
        if (sessions <= 1) return "即将截止，请核对剩余成交";
        if (sessions <= 5) return "距截止 " + sessions + " 个已核实交易日";
        return "已安排 · 截止 " + plan.deadline();
    }

    static BigDecimal estimate(Book book, Map<LocalDate, MarketDay> market, List<Funding> flows,
                               LocalDate date, LocalDate fundedThrough, Mode mode) {
        if (book.start() == null || book.openingEquity() == null || date.isBefore(book.start())) return null;
        if (book.openingTransferId() != null && flows.stream().noneMatch(Funding::opening)) return null;
        BigDecimal equity = book.openingEquity();
        for (var flow : flows) {
            if (flow.dated() && !flow.opening() && !flow.date().isBefore(book.start()) && !flow.date().isAfter(fundedThrough)) {
                equity = equity.add(flow.amount());
            }
        }
        for (var group : book.groups()) equity = equity.add(calculate(group, market, date, mode).from(book.start()).knownNet());
        return equity;
    }

    private static Funding funding(Book book, Transfer transfer, long accountId) {
        boolean incoming = transfer.getToAccountId() == accountId;
        LocalDate dated = book.fundingDates().get(transfer.getId());
        LocalDate effective = dated == null ? transfer.getOccurredAt() : dated;
        if (effective == null) effective = transfer.getSubmittedAt() == null ? FuturesRollMarket.today()
                : transfer.getSubmittedAt().toLocalDate();
        return new Funding(transfer.getId(), effective,
                incoming ? transfer.receivedAmount() : transfer.getAmount().negate(), dated != null || transfer.getOccurredAt() != null,
                Objects.equals(book.openingTransferId(), transfer.getId()));
    }

    private static BigDecimal knownSum(Stream<BigDecimal> values) {
        var list = values.toList();
        return list.stream().anyMatch(Objects::isNull) ? null : list.stream().reduce(ZERO, BigDecimal::add);
    }

    private static String risk(Book book, BigDecimal equity, BigDecimal available, boolean stale) {
        if (equity != null && equity.signum() <= 0) return "权益不为正，请核对券商账户";
        if (available != null && available.signum() < 0) return "资金余量为负，请核对券商账户";
        if (available != null && book.lowFunds() != null && available.compareTo(book.lowFunds()) < 0) return "资金余量低于设定阈值";
        if (stale) return "有仓位行情待更新";
        if (available == null) return "资金余量待核对";
        return "资金余量为正";
    }

    @Transactional
    public void enable(long family, long id) {
        lock(family, id);
        if (books.find(family, id).isEmpty() && books.insert(family, id, write(Book.empty())) != 1) throw stale();
    }

    @Transactional
    public void fund(long family, long member, long id, long revision, LocalDate date, BigDecimal amount,
                     Long source, Long existing, boolean outgoing) {
        if (eligible(requireAccount(family, id))) throw new IllegalArgumentException("请在通用填报登记期货出入金");
        past(date);
        if (source != null && existing != null) throw new IllegalArgumentException("请选择一种资金录入方式");
        if (source == null && existing == null) throw new IllegalArgumentException("请选择对应的通用划转");
        edit(family, id, revision, book -> recordFunding(family, member, id, date, amount, source, existing, outgoing, book));
    }

    private Book recordFunding(long family, long member, long id, LocalDate date, BigDecimal amount,
                               Long source, Long existing, boolean outgoing, Book book) {
            Long transferId = existing;
            if (existing != null) {
                var transfer = transfers.findById(family, existing).filter(t -> !t.isDraft()
                        && (outgoing ? t.getFromAccountId() == id : t.getToAccountId() == id))
                        .orElseThrow(() -> new IllegalArgumentException("请选择本账户同方向的已记划转"));
                if (!contains(periods.findById(family, transfer.getPeriodId()).orElse(null), date)) {
                    throw new IllegalArgumentException("实际到账日须在这笔划转的账期内");
                }
        } else {
                positive(amount, "金额");
                if (source == id) throw new IllegalArgumentException("请选择另一个账户");
                requireAccount(family, source);
                Period period = periods.findBalancePeriod(family).filter(p -> contains(p, date))
                        .orElseThrow(() -> new IllegalArgumentException("历史划转请先在通用填报登记，再在这里关联"));
                var receipt = new EntryService.WriteReceipt("MANUAL");
                entry.addTransfer(family, member, period.getId(), outgoing ? id : source, outgoing ? source : id,
                        amount, null, "期货账户出入金", false, receipt);
                transferId = Objects.requireNonNull(receipt.lastTransferId());
            }
        var dates = new HashMap<>(book.fundingDates());
        dates.put(transferId, date);
        return book.withFundingDates(dates);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void open(long family, long id, long revision, Product product, Cycle cycle, Trade trade) {
        if (product == null || cycle == null || trade.kind().exits()) throw new IllegalArgumentException("请选择标的及滚动周期");
        var period = periods.lockBalancePeriod(family).orElse(null);
        var account = lock(family, id);
        boolean unified = eligible(account);
        if (unified && trade.kind() != Kind.OPEN) throw new IllegalArgumentException("请录入实际开仓成交");
        edit(family, id, revision, true, book -> {
            var choice = market.contracts(product, trade.date()).contracts().stream()
                    .filter(q -> q.code().equals(trade.contract())).findFirst()
                    .orElseThrow(() -> new IllegalArgumentException("请选择该交易日与所选标的对应的合约"));
            Trade opening = openingTrade(trade, choice);
            validateTrade(product, opening);
            var groups = new ArrayList<>(book.groups());
            if (groups.size() >= 100) throw new IllegalArgumentException("已到仓位组数上限");
            groups.add(new Group(UUID.randomUUID().toString(), product, cycle, List.of(opening), null));
            Book next = book.withGroups(groups);
            if (unified) {
                if (book.groups().isEmpty() && book.openingEquity() == null && book.adoptedPeriods().isEmpty()) {
                    next = next.withCompleteCoverage(true);
                }
                equityService.update(family, period, account, next, null);
            }
            return next;
        });
    }

    static Trade openingTrade(Trade trade, FuturesRollMarket.ContractChoice choice) {
        if (trade.kind() != Kind.BASELINE) return trade;
        BigDecimal price = trade.price() == null ? choice.settlement() : trade.price();
        if (price == null) throw new IllegalArgumentException("该日结算价暂缺，请填写起算结算价");
        return new Trade(trade.id(), trade.kind(), trade.contract(), trade.date(), trade.lots(), price,
                null, null, trade.referenceMargin());
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void trade(long family, long id, long revision, String groupId, Trade trade, String replaceId) {
        recordTrade(family, id, revision, groupId, trade, replaceId, false);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void closeEarly(long family, long id, long revision, String groupId, Trade trade) {
        if (trade.kind() != Kind.CLOSE) throw new IllegalArgumentException("请选择平仓成交");
        recordTrade(family, id, revision, groupId, trade, null, true);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void deleteGroup(long family, long id, long revision, String groupId, boolean confirmed) {
        if (!confirmed) throw new IllegalArgumentException("请确认删除这组误录仓位");
        editPositions(family, id, revision, book -> {
            var groups = new ArrayList<>(book.groups());
            if (!groups.removeIf(group -> group.id().equals(groupId))) {
                throw new IllegalArgumentException("找不到这个滚贴水仓位");
            }
            return book.withGroups(groups);
        });
    }

    private void recordTrade(long family, long id, long revision, String groupId, Trade trade,
                             String replaceId, boolean endWhenFlat) {
        editPositions(family, id, revision, book -> replaceGroup(book, groupId, group -> {
            validateTrade(group.product(), trade);
            var trades = new ArrayList<>(group.trades());
            if (replaceId == null || replaceId.isBlank()) {
                if (trade.kind() == Kind.BASELINE) throw new IllegalArgumentException("已有仓请从新组接入");
                if (trades.size() >= 5000) throw new IllegalArgumentException("已到该组记录上限");
                trades.add(trade);
            } else {
                int index = java.util.stream.IntStream.range(0, trades.size()).filter(i -> trades.get(i).id().equals(replaceId))
                        .findFirst().orElseThrow(() -> new IllegalArgumentException("记录已变化"));
                var before = trades.get(index);
                if (before.kind() != trade.kind()) throw new IllegalArgumentException("补正请保留原成交类型");
                trades.set(index, new Trade(before.id(), trade.kind(), trade.contract(), trade.date(), trade.lots(),
                        trade.price(), trade.fee(), trade.index(), trade.referenceMargin()));
            }
            Group updated = group.withTrades(trades);
            validatePositions(updated);
            if (endWhenFlat && trades.stream().mapToInt(t -> t.kind().exits() ? -t.lots() : t.lots()).sum() == 0) {
                return updated.withPlan(null);
            }
            return updated;
        }));
    }

    private void editPositions(long family, long id, long revision, UnaryOperator<Book> change) {
        Period period = periods.lockBalancePeriod(family).orElse(null);
        Account account = lock(family, id);
        edit(family, id, revision, book -> {
            Book next = change.apply(book);
            if (period != null && eligible(account)) {
                equityService.update(family, period, account, next, null);
            }
            return next;
        });
    }

    @Transactional
    public void plan(long family, long id, long revision, String groupId, String old, String target,
                     LocalDate deadline, LocalDate day, int closeLots, int targetLots, List<LocalDate> sessions) {
        edit(family, id, revision, book -> replaceGroup(book, groupId, group -> {
            if (day == null || deadline == null || day.isAfter(deadline) || !group.product().accepts(old)
                    || closeLots < 1 || targetLots < 0 || targetLots > 100_000
                    || (targetLots > 0 && (!group.product().accepts(target) || target.compareTo(old) <= 0))) {
                throw new IllegalArgumentException("请核对计划日期、合约与手数");
            }
            int held = group.trades().stream().filter(t -> t.contract().equals(old))
                    .mapToInt(t -> t.kind().exits() ? -t.lots() : t.lots()).sum();
            if (closeLots > held) throw new IllegalArgumentException("计划平仓超过该组可平手数");
            if (!sessions.isEmpty() && (sessions.size() != 6 || sessions.stream().distinct().count() != 6
                    || !sessions.getLast().equals(deadline) || sessions.stream().anyMatch(d -> d.isBefore(deadline.minusDays(25))))) {
                throw new IllegalArgumentException("请填写截止日及之前连续 5 个交易日，按日期排序，以交易所公告为准");
            }
            return group.withPlan(new RollPlan(old, targetLots == 0 ? null : target, deadline, day,
                    closeLots, targetLots, group.trades().size(), sessions));
        }));
    }

    @Transactional
    public void broker(long family, long id, long revision, BrokerDay submission) {
        past(submission.date());
        if (submission.equity() == null) throw new IllegalArgumentException("请填写券商权益");
        nonnegative(submission.margin(), "保证金");
        nonnegative(submission.orderMargin(), "挂单保证金");
        edit(family, id, revision, book -> {
            if (book.start() == null || submission.date().isBefore(book.start())) {
                throw new IllegalArgumentException("请选择首笔持仓日期及之后的券商结算单");
            }
            if (book.adoptedPeriods().containsKey(submission.date())) {
                throw new IllegalArgumentException("这份结算单已入账。余额补正请在通用填报处理");
            }
            var days = new ArrayList<>(book.brokerDays());
            days.removeIf(s -> s.date().equals(submission.date()));
            days.add(submission);
            return book.withBrokerDays(days);
        });
    }

    @Transactional
    public void preferences(long family, long id, long revision, boolean coverage, boolean pause, BigDecimal threshold) {
        nonnegative(threshold, "低可用资金阈值");
        edit(family, id, revision, book -> {
            if (!coverage) books.pauseProgress(family, id);
            return book.withCompleteCoverage(coverage).withRemindersPaused(pause).withLowFunds(threshold);
        });
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void confirmOpeningBalance(long family, long member, long id, long revision, BigDecimal savedBalance) {
        Period period = periods.lockBalancePeriod(family).orElse(null);
        Account account = lock(family, id);
        edit(family, id, revision, book -> {
            equityService.confirmOpeningBalance(family, period, account, book, member, savedBalance);
            return book;
        });
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void adopt(long family, long member, long id, long revision, LocalDate date) {
        var locked = periods.lockBalancePeriod(family).orElse(null);
        var account = lock(family, id);
        edit(family, id, revision, book -> {
            var progress = books.progress(family, id).orElse(null);
            if (book.adoptedPeriods().containsKey(date)
                    && (!eligible(account) || progress != null && !progress.paused())) return book;
            BrokerDay broker = book.brokerDays().stream().max(Comparator.comparing(BrokerDay::date))
                    .filter(day -> day.date().equals(date)).orElseThrow(FuturesRollService::stale);
            Period period = locked;
            var funding = transfers.findCommittedForAccount(family, id).stream().map(t -> funding(book, t, id)).toList();
            var marketDay = eligible(account) ? market.load(date, date).get(date) : null;
            Adoption adoption = checkAdoption(account, book, period, broker, funding, marketDay, FuturesRollMarket.today());
            if (adoption.problem() != null) throw new IllegalArgumentException(adoption.problem());
            entry.submitBalance(family, member, period.getId(), id, broker.equity(), List.of(), List.of(), "采用期货券商结算权益 " + date);
            if (adoption.anchorNotional() != null) {
                var start = new EquityProgress(id, date, adoption.anchorNotional(), true,
                        FuturesEquityCalculator.coveredTrades(book, date, true), ZERO, date, "SETTLEMENT", false);
                if (books.saveProgress(family, start) < 1) throw stale();
                equityService.apply(family, period, account, book, start, member);
            }
            var adopted = new HashMap<>(book.adoptedPeriods());
            adopted.put(date, period.getId());
            return book.withAdoptedPeriods(adopted);
        });
    }

    private static Adoption checkAdoption(Account account, Book book, Period period, BrokerDay broker,
                                          List<Funding> funding, MarketDay marketDay, LocalDate today) {
        LocalDate date = broker.date();
        if (!contains(period, today) || !contains(period, date)) {
            return new Adoption(null, "请填写当前账期内的券商结算单。");
        }
        if (!broker.wholeAccount()) {
            return new Adoption(null, "请补录整个期货账户的结算单，并勾选「这份结算单包括整个账户」。");
        }
        if (funding.stream().anyMatch(f -> f.date().isAfter(date) || !f.dated() && f.date().equals(date))) {
            return new Adoption(null, "这份结算单之后已有转账，或当天有转账的到账日待核对。请使用这些转账到账后的结算单。");
        }
        if (broker.missingNetFunding() != null && broker.missingNetFunding().signum() != 0) {
            return new Adoption(null, "请先在填报页补记出入金，再更新结算单的核对记录。");
        }
        if (!eligible(account)) return new Adoption(null, null);
        if (!book.completeCoverage()) {
            return new Adoption(null, "请核对券商持仓，在「设置」里确认全部持仓都已录入。");
        }
        return FuturesEquityCalculator.settledNotional(book, marketDay, date)
                .map(mark -> new Adoption(mark, null))
                .orElseGet(() -> new Adoption(null, "这一天的持仓还缺结算价。请到「设置」补拉这一天的行情，再回来确认。"));
    }

    private static boolean eligible(Account account) {
        return FuturesEquityService.eligible(account);
    }

    private void edit(long family, long id, long revision, UnaryOperator<Book> change) {
        edit(family, id, revision, false, change);
    }

    private void edit(long family, long id, long revision, boolean allowCreate, UnaryOperator<Book> change) {
        lock(family, id);
        var row = books.find(family, id).orElse(null);
        if (row == null && !allowCreate) throw new IllegalArgumentException("请先开启滚贴水");
        if ((row == null ? 0 : row.revision()) != revision) throw stale();
        Book previous = row == null ? Book.empty() : read(row);
        Book next = change.apply(previous);
        if (next.openingEquity() == null && next.groups() != previous.groups()) {
            LocalDate firstTrade = firstTradeDate(next).orElse(next.start());
            if (!Objects.equals(firstTrade, next.start())) next = next.withStart(firstTrade);
        }
        if (row == null) {
            if (books.insert(family, id, write(next)) != 1) throw stale();
        } else if (!next.equals(previous) && books.update(family, id, revision, write(next)) != 1) throw stale();
    }

    private Account lock(long family, long id) {
        books.lockAccount(family, id).orElseThrow(() -> new IllegalArgumentException("账户不存在或已归档"));
        return requireAccount(family, id);
    }

    public Account requireAccount(long family, long id) {
        return accounts.findById(family, id).filter(FuturesRollService::supports)
                .orElseThrow(() -> new IllegalArgumentException("请选择可用的人民币账户"));
    }

    private static Book replaceGroup(Book book, String id, UnaryOperator<Group> action) {
        var result = new ArrayList<>(book.groups());
        for (int i = 0; i < result.size(); i++) {
            if (result.get(i).id().equals(id)) {
                result.set(i, action.apply(result.get(i)));
                return book.withGroups(result);
            }
        }
        throw new IllegalArgumentException("找不到这个滚贴水仓位");
    }

    private static Optional<LocalDate> firstTradeDate(Book book) {
        return book.groups().stream().flatMap(group -> group.trades().stream()).map(Trade::date)
                .min(Comparator.naturalOrder());
    }

    private static void validateTrade(Product product, Trade trade) {
        past(trade.date());
        if (trade.date().isBefore(product.firstTrade)) {
            throw new IllegalArgumentException("成交日期早于该标的上市日");
        }
        if (!product.accepts(trade.contract()) || trade.lots() < 1 || trade.lots() > 100_000) {
            throw new IllegalArgumentException("请填写该品种的合约代码和有效手数");
        }
        positive(trade.price(), "价格");
        if (trade.index() != null) positive(trade.index(), "成交时的指数点位");
        nonnegative(trade.fee(), "费用");
        nonnegative(trade.referenceMargin(), "保证金参考");
    }

    private static boolean contains(Period p, LocalDate date) {
        return p != null && date != null && !date.isBefore(p.getPeriodStart()) && !date.isAfter(p.getPeriodEnd());
    }

    private static void past(LocalDate date) {
        if (date == null || date.isAfter(FuturesRollMarket.today())) throw new IllegalArgumentException("请核对日期");
    }

    private static void positive(BigDecimal value, String label) {
        if (value == null || value.signum() <= 0) throw new IllegalArgumentException(label + "须大于 0");
        nonnegative(value, label);
    }

    private static void nonnegative(BigDecimal value, String label) {
        if (value != null && (value.signum() < 0 || value.precision() - value.scale() > 14 || value.scale() > 4)) {
            throw new IllegalArgumentException("请核对" + label);
        }
    }

    private static IllegalArgumentException stale() { return new IllegalArgumentException("账本已更新，请重新核对后提交"); }

    private Book read(FuturesRollMapper.BookRow row) {
        try { return json.readValue(row.bookJson(), Book.class); }
        catch (JsonProcessingException ex) { throw new IllegalStateException("无法读取期货账本", ex); }
    }

    private String write(Book book) {
        try { return json.writeValueAsString(book); }
        catch (JsonProcessingException ex) { throw new IllegalStateException("无法保存期货账本", ex); }
    }
}
