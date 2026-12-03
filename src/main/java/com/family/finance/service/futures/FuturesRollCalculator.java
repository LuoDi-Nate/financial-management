package com.family.finance.service.futures;

import static com.family.finance.service.futures.FuturesRoll.*;

import java.math.BigDecimal;
import java.math.MathContext;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.TreeSet;

public final class FuturesRollCalculator {
    private static final BigDecimal ZERO = BigDecimal.ZERO;

    private FuturesRollCalculator() {}

    public record Profit(BigDecimal index, BigDecimal basis, BigDecimal settlementAdjustment, BigDecimal unallocated,
                         BigDecimal fees, boolean missingPrices, boolean missingFees) {
        public static Profit empty() { return new Profit(ZERO, ZERO, ZERO, ZERO, ZERO, false, false); }

        public Profit plus(Profit other) {
            return new Profit(index.add(other.index), basis.add(other.basis),
                    settlementAdjustment.add(other.settlementAdjustment), unallocated.add(other.unallocated),
                    fees.add(other.fees), missingPrices || other.missingPrices, missingFees || other.missingFees);
        }

        public BigDecimal gross() { return index.add(basis).add(settlementAdjustment).add(unallocated); }
        public BigDecimal knownNet() { return gross().subtract(fees); }
        public boolean complete() { return !missingPrices && !missingFees; }
    }

    public record Position(String contract, int lots, BigDecimal mark, BigDecimal notional, BigDecimal referenceMargin) {}
    public record Result(Map<LocalDate, Profit> days, List<Position> positions) {
        public Profit from(LocalDate date) {
            return days.entrySet().stream().filter(day -> !day.getKey().isBefore(date))
                    .map(Map.Entry::getValue).reduce(Profit.empty(), Profit::plus);
        }
    }

    public record RollStatus(int closeRemaining, int openRemaining) {
        public boolean complete() { return closeRemaining == 0 && openRemaining == 0; }
    }

    private record Point(BigDecimal price, BigDecimal future, BigDecimal index) {}

    private static final class Lot {
        private int count;
        private Point anchor;
        private final BigDecimal marginPerLotPoint;
        private final LocalDate baselineDay;
        private final LocalDate openedOn;

        private Lot(Trade trade, Point anchor) {
            count = trade.lots();
            this.anchor = anchor;
            openedOn = trade.date();
            baselineDay = trade.kind() == Kind.BASELINE ? trade.date() : null;
            marginPerLotPoint = trade.referenceMargin() == null ? null
                    : trade.referenceMargin().divide(trade.price().multiply(BigDecimal.valueOf(count)), MathContext.DECIMAL128);
        }
    }

    public static Result calculate(Group group, Map<LocalDate, MarketDay> market, LocalDate end, Mode mode) {
        Map<LocalDate, List<Trade>> trades = tradesByDay(group, end);
        if (trades.isEmpty()) return new Result(Map.of(), List.of());

        var dates = new TreeSet<>(trades.keySet());
        LocalDate start = dates.first();
        market.keySet().stream().filter(d -> !d.isBefore(start) && !d.isAfter(end)).forEach(dates::add);
        Map<String, List<Lot>> held = new LinkedHashMap<>();
        Map<LocalDate, Profit> days = new TreeMap<>();
        for (LocalDate date : dates) {
            MarketDay day = market.get(date);
            Mode effective = date.equals(end) ? mode : Mode.SETTLEMENT;
            var profit = Profit.empty();
            // A published previous settlement can bridge a missing historical mark without attributing it to today.
            if (day != null) for (var entry : held.entrySet()) {
                Quote quote = day.contracts().get(entry.getKey());
                if (quote == null || quote.previousSettlement() == null) continue;
                for (Lot lot : entry.getValue()) {
                    if (lot.anchor.price.compareTo(quote.previousSettlement()) == 0) continue;
                    Point previous = new Point(quote.previousSettlement(), null, null);
                    Profit gap = segment(lot.anchor, previous, lot.count, group.product().multiplier);
                    days.merge(date.minusDays(1), gap.plus(missing()), Profit::plus);
                    lot.anchor = previous;
                }
            }
            for (Trade trade : trades.getOrDefault(date, List.of())) {
                Point point = tradePoint(group.product(), trade, day);
                List<Lot> lots = held.computeIfAbsent(trade.contract(), unused -> new ArrayList<>());
                if (trade.kind().exits()) {
                    profit = profit.plus(close(lots, trade.lots(), point, group.product().multiplier));
                } else {
                    lots.add(new Lot(trade, point));
                }
                if (trade.kind() != Kind.BASELINE) {
                    profit = profit.plus(new Profit(ZERO, ZERO, ZERO, ZERO,
                            trade.fee() == null ? ZERO : trade.fee(), false, trade.fee() == null));
                }
            }
            for (var entry : held.entrySet()) {
                if (entry.getValue().isEmpty()) continue;
                Point mark = mark(group.product(), day, entry.getKey(), effective, false);
                for (Lot lot : entry.getValue()) {
                    if (date.equals(lot.baselineDay)) continue;
                    if (mark == null) {
                        profit = profit.plus(missing());
                    } else {
                        profit = profit.plus(segment(lot.anchor, mark, lot.count, group.product().multiplier));
                        lot.anchor = mark;
                    }
                }
            }
            days.merge(date, profit, Profit::plus);
        }
        var positions = new ArrayList<Position>();
        for (var entry : held.entrySet()) {
            List<Lot> lots = entry.getValue();
            int count = lots.stream().mapToInt(lot -> lot.count).sum();
            if (count == 0) continue;
            Point mark = mark(group.product(), market.get(end), entry.getKey(), mode, false);
            BigDecimal price = mark != null ? mark.price
                    : lots.stream().allMatch(lot -> end.equals(lot.openedOn))
                        ? lots.getLast().anchor.price : null;
            BigDecimal exposure = price == null ? null : price.multiply(weight(count, group.product().multiplier));
            BigDecimal margin = price == null || lots.stream().anyMatch(lot -> lot.marginPerLotPoint == null) ? null : lots.stream()
                    .map(lot -> lot.marginPerLotPoint.multiply(BigDecimal.valueOf(lot.count)).multiply(price))
                    .reduce(ZERO, BigDecimal::add).setScale(2, java.math.RoundingMode.HALF_EVEN);
            positions.add(new Position(entry.getKey(), count, price, exposure, margin));
        }
        return new Result(days, List.copyOf(positions));
    }

    public static void validatePositions(Group group) {
        Map<String, Integer> balance = new LinkedHashMap<>();
        group.trades().stream().sorted(Comparator.comparing(Trade::date)).forEach(trade -> {
            int change = trade.kind().exits() ? -trade.lots() : trade.lots();
            int total = balance.merge(trade.contract(), change, Math::addExact);
            if (total < 0) throw new IllegalArgumentException("该组 " + trade.contract() + " 的可平手数不足");
            if (total > 100_000) throw new IllegalArgumentException("该组合约持仓手数超出上限");
        });
    }

    private static Map<LocalDate, List<Trade>> tradesByDay(Group group, LocalDate end) {
        Map<LocalDate, List<Trade>> result = new TreeMap<>();
        for (Trade trade : group.trades()) {
            if (!trade.date().isAfter(end)) result.computeIfAbsent(trade.date(), unused -> new ArrayList<>()).add(trade);
        }
        return result;
    }

    private static Point tradePoint(Product product, Trade trade, MarketDay day) {
        if (trade.kind() == Kind.DELIVERY) {
            Quote official = day == null ? null : day.contracts().get(trade.contract());
            BigDecimal matched = official != null && Long.valueOf(0).equals(official.openInterest())
                    && official.settlement() != null && official.settlement().compareTo(trade.price()) == 0
                    ? trade.price() : null;
            return new Point(trade.price(), matched, matched);
        }
        if (trade.kind() == Kind.BASELINE) {
            Point marketPoint = mark(product, day, trade.contract(), Mode.SETTLEMENT, true);
            return marketPoint != null && marketPoint.price.compareTo(trade.price()) == 0
                    ? marketPoint : new Point(trade.price(), null, null);
        }
        return new Point(trade.price(), trade.price(), trade.index());
    }

    private static Point mark(Product product, MarketDay day, String contract, Mode mode, boolean allowDeliveryDay) {
        if (day == null) return null;
        Quote quote = day.contracts().get(contract);
        if (quote == null || (!allowDeliveryDay && mode == Mode.SETTLEMENT && Long.valueOf(0).equals(quote.openInterest())
                && !day.date().isBefore(expiryReference(contract)))) return null;
        BigDecimal price = mode == Mode.CLOSE ? quote.close() : quote.settlement();
        return price == null ? null : new Point(price, quote.close(), day.indices().get(product));
    }

    private static Profit close(List<Lot> held, int count, Point point, int multiplier) {
        var iterator = held.iterator();
        var profit = Profit.empty();
        while (count > 0 && iterator.hasNext()) {
            Lot lot = iterator.next();
            int taken = Math.min(count, lot.count);
            profit = profit.plus(segment(lot.anchor, point, taken, multiplier));
            lot.count -= taken;
            count -= taken;
            if (lot.count == 0) iterator.remove();
        }
        if (count != 0) throw new IllegalArgumentException("该组可平手数不足");
        return profit;
    }

    private static Profit segment(Point first, Point last, int count, int multiplier) {
        if (first == null || last == null) return missing();
        BigDecimal weight = weight(count, multiplier);
        BigDecimal pnl = last.price.subtract(first.price).multiply(weight);
        if (pnl.signum() == 0 && first.equals(last)) return Profit.empty();
        if (first.future == null || first.index == null || last.future == null || last.index == null) {
            return new Profit(ZERO, ZERO, ZERO, pnl, ZERO, false, false);
        }
        BigDecimal index = last.index.subtract(first.index).multiply(weight);
        BigDecimal basis = last.future.subtract(first.future).multiply(weight).subtract(index);
        return new Profit(index, basis, pnl.subtract(index).subtract(basis), ZERO, ZERO, false, false);
    }

    private static Profit missing() { return new Profit(ZERO, ZERO, ZERO, ZERO, ZERO, true, false); }

    private static BigDecimal weight(int count, int multiplier) {
        return BigDecimal.valueOf((long) count * multiplier);
    }

    public static LocalDate expiryReference(String contract) {
        int year = 2000 + Integer.parseInt(contract.substring(2, 4));
        int month = Integer.parseInt(contract.substring(4, 6));
        return YearMonth.of(year, month).atDay(1).with(java.time.temporal.TemporalAdjusters.dayOfWeekInMonth(3,
                java.time.DayOfWeek.FRIDAY));
    }

    public static RollStatus rollStatus(Group group) {
        RollPlan plan = group.plan();
        if (plan == null) return new RollStatus(0, 0);
        int closed = 0;
        int opened = 0;
        for (Trade trade : group.trades().stream().skip(plan.originalCount()).toList()) {
            if (trade.kind().exits() && plan.oldContract().equals(trade.contract())) closed += trade.lots();
            if (plan.targetContract() != null && plan.targetContract().equals(trade.contract())) {
                if (trade.kind() == Kind.OPEN) opened += trade.lots();
                if (trade.kind().exits()) opened -= trade.lots();
            }
        }
        return new RollStatus(Math.max(0, plan.closeLots() - closed), Math.max(0, plan.targetLots() - opened));
    }
}
