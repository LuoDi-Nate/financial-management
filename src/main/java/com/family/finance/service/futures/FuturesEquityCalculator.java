package com.family.finance.service.futures;

import static com.family.finance.service.futures.FuturesRoll.*;

import com.family.finance.repository.FuturesRollMapper.EquityProgress;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

final class FuturesEquityCalculator {
    enum PriceMode { TRADE, CLOSE, SETTLEMENT }
    record Valuation(LocalDate date, PriceMode mode, BigDecimal net, BigDecimal notional) {}
    private record Fill(Product product, Trade trade) {
        long units() { return (trade.kind().exits() ? -1L : 1L) * trade.lots() * product.multiplier; }
    }

    private FuturesEquityCalculator() {}

    static String coveredTrades(Book book, LocalDate date, boolean settled) {
        MessageDigest hash;
        try { hash = MessageDigest.getInstance("SHA-256"); }
        catch (NoSuchAlgorithmException ex) { throw new IllegalStateException(ex); }
        for (Fill fill : fills(book, date)) {
            Trade t = fill.trade();
            if (afterAnchor(t, date, settled)) continue;
            String row = t.id() + "|" + t.date() + "|" + t.contract() + "|" + t.kind() + "|" + t.lots() + "|"
                    + decimal(t.price()) + "|" + decimal(t.fee()) + "\n";
            hash.update(row.getBytes(StandardCharsets.UTF_8));
        }
        return HexFormat.of().formatHex(hash.digest());
    }

    private static String decimal(BigDecimal n) { return n == null ? "" : n.stripTrailingZeros().toPlainString(); }

    static Optional<BigDecimal> settledNotional(Book book, MarketDay day, LocalDate date) {
        return markedValue(quantities(fills(book, date)), day, PriceMode.SETTLEMENT, Map.of(), date);
    }

    static Optional<Valuation> value(Book book, EquityProgress progress, Map<LocalDate, MarketDay> market,
                                     LocalDate date) {
        List<Fill> fills = fills(book, date);
        Map<String, Long> positions = quantities(fills);
        Map<String, Long> previous = quantities(fills(book, date.minusDays(1)));
        Map<String, BigDecimal> tradeMarks = new LinkedHashMap<>();
        for (Fill fill : fills) {
            Trade t = fill.trade();
            if (t.date().equals(date) && previous.getOrDefault(t.contract(), 0L) == 0L) {
                tradeMarks.put(t.contract(), t.price());
            }
        }
        MarketDay day = market.get(date);
        PriceMode mode = PriceMode.SETTLEMENT;
        Optional<BigDecimal> mark = markedValue(positions, day, mode, Map.of(), date);
        if (mark.isEmpty()) {
            mode = PriceMode.CLOSE;
            mark = markedValue(positions, day, mode, Map.of(), date);
        }
        if (mark.isEmpty()) {
            mode = PriceMode.TRADE;
            mark = markedValue(positions, null, mode, tradeMarks, date);
        }
        if (mark.isEmpty()) return Optional.empty();

        BigDecimal net = mark.get().subtract(progress.anchorNotional());
        for (Fill fill : fills) {
            Trade t = fill.trade();
            if (!afterAnchor(t, progress.anchorDate(), progress.settledAnchor())) continue;
            net = net.subtract(t.price().multiply(BigDecimal.valueOf(fill.units())));
            if (t.fee() != null) net = net.subtract(t.fee());
        }
        return Optional.of(new Valuation(date, mode, net.setScale(2, RoundingMode.HALF_EVEN), mark.get()));
    }

    private static boolean afterAnchor(Trade trade, LocalDate date, boolean settled) {
        return settled ? trade.date().isAfter(date) : !trade.date().isBefore(date);
    }

    private static List<Fill> fills(Book book, LocalDate date) {
        List<Fill> fills = new ArrayList<>();
        for (Group group : book.groups()) {
            for (Trade trade : group.trades()) {
                if (!trade.date().isAfter(date)) fills.add(new Fill(group.product(), trade));
            }
        }
        fills.sort(Comparator.comparing((Fill f) -> f.trade().date()).thenComparing(f -> f.trade().id()));
        return fills;
    }

    private static Map<String, Long> quantities(List<Fill> fills) {
        Map<String, Long> quantities = new LinkedHashMap<>();
        for (Fill fill : fills) quantities.merge(fill.trade().contract(), fill.units(), Math::addExact);
        return quantities;
    }

    private static Optional<BigDecimal> markedValue(Map<String, Long> positions, MarketDay day, PriceMode mode,
                                                     Map<String, BigDecimal> tradeMarks, LocalDate date) {
        BigDecimal total = BigDecimal.ZERO;
        for (var position : positions.entrySet()) {
            if (position.getValue() == 0) continue;
            String contract = position.getKey();
            if (position.getValue() < 0 || FuturesRollCalculator.expiryReference(contract).isBefore(date)) return Optional.empty();
            Quote quote = day == null ? null : day.contracts().get(contract);
            BigDecimal price = switch (mode) {
                case SETTLEMENT -> quote == null ? null : quote.settlement();
                case CLOSE -> quote == null ? null : quote.close();
                case TRADE -> tradeMarks.get(contract);
            };
            if (price == null || price.signum() <= 0) return Optional.empty();
            total = total.add(price.multiply(BigDecimal.valueOf(position.getValue())));
        }
        return Optional.of(total);
    }
}
