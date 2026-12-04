package com.family.finance.service.futures;

import static com.family.finance.service.futures.FuturesRoll.*;
import static com.family.finance.service.futures.FuturesEquityCalculator.*;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.family.finance.domain.account.Account;
import com.family.finance.domain.account.AccountType;
import com.family.finance.domain.period.Period;
import com.family.finance.repository.AccountMapper;
import com.family.finance.repository.FuturesRollMapper;
import com.family.finance.repository.FuturesRollMapper.EquityProgress;
import com.family.finance.repository.PeriodMapper;
import com.family.finance.repository.MemberMapper;
import com.family.finance.repository.SnapshotMapper;
import com.family.finance.repository.StockValuationEventMapper;
import com.family.finance.repository.TransferMapper;
import com.family.finance.domain.snapshot.PeriodSnapshot;
import com.family.finance.service.EntryService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.Objects;
import java.util.stream.Stream;

@Service
@RequiredArgsConstructor
public class FuturesEquityService {
    private final AccountMapper accounts;
    private final FuturesRollMapper books;
    private final PeriodMapper periods;
    private final FuturesRollMarket market;
    private final EntryService entry;
    private final ObjectMapper json;
    private final MemberMapper members;
    private final SnapshotMapper snapshots;
    private final TransferMapper transfers;
    private final StockValuationEventMapper valuations;

    enum OpeningBasis { INELIGIBLE, HOLDINGS, FUNDED, CONFIRM_BALANCE }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public boolean refresh(long family, long id, Long memberId) {
        Period current = periods.lockBalancePeriod(family).orElse(null);
        if (current == null || books.lockAccount(family, id).isEmpty()) return false;
        var account = accounts.findById(family, id).filter(FuturesEquityService::eligible).orElse(null);
        var row = books.find(family, id).orElse(null);
        if (account == null || row == null) return false;
        try {
            return update(family, current, account, json.readValue(row.bookJson(), Book.class), memberId);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("无法读取期货账本", ex);
        }
    }

    static boolean eligible(Account account) {
        return account.getType() == AccountType.FUTURES && FuturesRollService.supports(account);
    }

    OpeningBasis openingBasis(long family, Period period, long id, Book book, BigDecimal balance) {
        if (!inCurrentPeriod(period) || book.openingEquity() != null || !book.adoptedPeriods().isEmpty()
                || book.groups().isEmpty() || book.groups().stream().flatMap(g -> g.trades().stream())
                        .anyMatch(trade -> trade.kind() == Kind.BASELINE)
                || !valuations.findRecentByAccount(family, id, 1).isEmpty()) {
            return OpeningBasis.INELIGIBLE;
        }
        if (!book.completeCoverage()) return OpeningBasis.HOLDINGS;
        // Transfers already changed the snapshot. Matching the net cash verifies the opening basis.
        BigDecimal funded = transfers.findCommittedForAccount(family, id).stream()
                .map(t -> Objects.equals(t.getToAccountId(), id) ? t.receivedAmount() : t.getAmount().negate())
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        if ((balance == null ? BigDecimal.ZERO : balance).compareTo(funded) == 0) return OpeningBasis.FUNDED;
        return balance == null ? OpeningBasis.INELIGIBLE : OpeningBasis.CONFIRM_BALANCE;
    }

    private BigDecimal balance(long family, Period period, long id) {
        return snapshots.findByPeriodAndAccount(family, period.getId(), id)
                .or(() -> snapshots.findLatestBefore(family, id, period.getPeriodStart(), 1).stream().findFirst())
                .map(PeriodSnapshot::getEndBalance).orElse(null);
    }

    boolean update(long family, Period period, Account account, Book book, Long memberId) {
        if (!inCurrentPeriod(period)) return false;
        long id = account.getId();
        var progress = books.progress(family, id).orElse(null);
        if (progress == null) {
            if (openingBasis(family, period, id, book, balance(family, period, id)) != OpeningBasis.FUNDED) return false;
            progress = start(family, id, book);
        }
        return apply(family, period, account, book, progress, memberId);
    }

    void confirmOpeningBalance(long family, Period period, Account account, Book book, long memberId, BigDecimal expected) {
        long id = account.getId();
        if (!eligible(account) || !inCurrentPeriod(period) || books.progress(family, id).isPresent()) {
            throw new IllegalArgumentException("余额更新状态已变化，请刷新页面后核对。");
        }
        BigDecimal saved = balance(family, period, id);
        if (saved == null || expected == null || expected.compareTo(saved) != 0
                || openingBasis(family, period, id, book, saved) != OpeningBasis.CONFIRM_BALANCE) {
            throw new IllegalArgumentException("已记余额或持仓已变化，请刷新页面后核对。");
        }
        apply(family, period, account, book, start(family, id, book), memberId);
    }

    private EquityProgress start(long family, long id, Book book) {
        LocalDate first = book.groups().stream().flatMap(group -> group.trades().stream()).map(Trade::date)
                .min(Comparator.naturalOrder()).orElseThrow();
        var progress = new EquityProgress(id, first, BigDecimal.ZERO, false,
                coveredTrades(book, first, false), BigDecimal.ZERO, null, null, false);
        if (books.saveProgress(family, progress) < 1) throw new IllegalStateException("期货估值起点未保存");
        return progress;
    }

    private static boolean inCurrentPeriod(Period period) {
        var today = FuturesRollMarket.today();
        return period != null && !today.isBefore(period.getPeriodStart()) && !today.isAfter(period.getPeriodEnd());
    }

    boolean apply(long family, Period period, Account account, Book book, EquityProgress progress, Long memberId) {
        if (progress.paused()) return false;
        if (!progress.coveredTrades().equals(coveredTrades(book, progress.anchorDate(), progress.settledAnchor()))) {
            books.pauseProgress(family, account.getId());
            return false;
        }
        LocalDate today = FuturesRollMarket.today();
        if (!inCurrentPeriod(period)) return false;
        var history = market.load(progress.anchorDate(), today);
        LocalDate lastTrade = book.groups().stream().flatMap(group -> group.trades().stream()).map(Trade::date)
                .filter(d -> !d.isAfter(today)).max(Comparator.naturalOrder()).orElse(progress.anchorDate());
        LocalDate earliest = lastTrade.isAfter(progress.anchorDate()) ? lastTrade : progress.anchorDate();
        var current = Stream.concat(history.keySet().stream(), Stream.of(earliest))
                .filter(d -> !d.isBefore(earliest)).distinct().sorted(Comparator.reverseOrder())
                .map(d -> value(book, progress, history, d)).flatMap(java.util.Optional::stream)
                .findFirst().orElse(null);
        if (current == null || olderThanRecorded(progress, current)) return false;

        BigDecimal delta = current.net().subtract(progress.appliedNet());
        if (delta.signum() == 0 && current.date().equals(progress.valuationDate())
                && current.mode().name().equals(progress.priceMode())) return true;
        Long actor = memberId != null ? memberId : account.getPrimaryOwnerMemberId();
        if (actor == null) actor = members.findActiveByFamily(family).stream().findFirst()
                .map(m -> m.getId()).orElse(null);
        if (actor == null && delta.signum() != 0) return false;
        if (delta.signum() != 0) {
            entry.applyFuturesValuation(period, account, actor, delta, "期货估值 · " + current.date());
        }
        if (books.saveProgress(family, new EquityProgress(account.getId(), progress.anchorDate(), progress.anchorNotional(),
                progress.settledAnchor(), progress.coveredTrades(), current.net(), current.date(),
                current.mode().name(), false)) < 1) throw new IllegalStateException("期货估值进度未保存");
        return true;
    }

    private static boolean olderThanRecorded(EquityProgress progress, Valuation current) {
        if (progress.valuationDate() == null) return false;
        return current.date().isBefore(progress.valuationDate())
                || current.date().equals(progress.valuationDate())
                && current.mode().compareTo(PriceMode.valueOf(progress.priceMode())) < 0;
    }
}
