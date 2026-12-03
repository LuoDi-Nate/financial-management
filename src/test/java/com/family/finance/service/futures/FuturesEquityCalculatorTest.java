package com.family.finance.service.futures;

import static com.family.finance.service.futures.FuturesRoll.*;
import static com.family.finance.service.futures.FuturesEquityCalculator.*;
import static org.assertj.core.api.Assertions.assertThat;
import com.family.finance.repository.FuturesRollMapper.EquityProgress;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class FuturesEquityCalculatorTest {
    private static final LocalDate OPEN_DAY = LocalDate.of(2026, 10, 8);
    private static final LocalDate MARK_DAY = OPEN_DAY.plusDays(1);
    private static final String CONTRACT = "IC2703";

    @Test
    void exposureDoesNotAddToEquityAndFeesAreIncludedOnce() {
        Book book = book(trade("open", Kind.OPEN, OPEN_DAY, 1, "5000", "12"));
        EquityProgress progress = start(book);
        assertThat(value(book, progress, Map.of(), OPEN_DAY).orElseThrow().net()).isEqualByComparingTo("-12");
        var mark = value(book, progress, Map.of(MARK_DAY, quote("5070", "5080")), MARK_DAY).orElseThrow();
        assertThat(mark.net()).isEqualByComparingTo("15988");
        assertThat(mark.notional()).isEqualByComparingTo("1016000");
    }

    @Test
    void settledAnchorExcludesCoveredExecutionAndFees() {
        Book book = book(trade("open", Kind.OPEN, OPEN_DAY, 1, "5000", "12"));
        var anchor = settledNotional(book, quote("5090", "5100"), OPEN_DAY).orElseThrow();
        var progress = new EquityProgress(7, OPEN_DAY, anchor, true, coveredTrades(book, OPEN_DAY, true),
                BigDecimal.ZERO, OPEN_DAY, "SETTLEMENT", false);
        assertThat(value(book, progress, Map.of(MARK_DAY, quote("5070", "5080")), MARK_DAY)
                .orElseThrow().net()).isEqualByComparingTo("-4000");
        Book amended = book(trade("open", Kind.OPEN, OPEN_DAY, 1, "5010", "12"));
        assertThat(coveredTrades(amended, OPEN_DAY, true)).isNotEqualTo(progress.coveredTrades());
    }

    @Test
    void closingAllPositionsUsesExecutionWithoutMarketQuote() {
        Book book = book(trade("open", Kind.OPEN, OPEN_DAY, 1, "5000", "12"),
                trade("close", Kind.CLOSE, MARK_DAY, 1, "5100", "8"));
        var result = value(book, start(book), Map.of(), MARK_DAY).orElseThrow();
        assertThat(result.net()).isEqualByComparingTo("19980");
        assertThat(result.notional()).isZero();
    }

    @Test
    void missingQuoteDoesNotTurnOpenPositionIntoZeroValue() {
        Book book = book(trade("open", Kind.OPEN, OPEN_DAY, 1, "5000", "0"));
        assertThat(value(book, start(book), Map.of(), MARK_DAY)).isEmpty();
    }

    @Test
    void closePriceCanBeReplacedBySettlementWithoutReapplyingOpeningFees() {
        Book book = book(trade("open", Kind.OPEN, OPEN_DAY, 1, "5000", "12"));
        var close = value(book, start(book), Map.of(MARK_DAY, quote("5070", null)), MARK_DAY).orElseThrow();
        var settled = value(book, start(book), Map.of(MARK_DAY, quote("5070", "5080")), MARK_DAY).orElseThrow();
        assertThat(close.mode()).isEqualTo(PriceMode.CLOSE);
        assertThat(settled.mode()).isEqualTo(PriceMode.SETTLEMENT);
        assertThat(settled.net().subtract(close.net())).isEqualByComparingTo("2000");
    }

    private static Book book(Trade... trades) {
        return Book.empty().withGroups(List.of(new Group("group", Product.IC, Cycle.MONTH, List.of(trades), null)));
    }

    private static Trade trade(String id, Kind kind, LocalDate date, int lots, String price, String fee) {
        return new Trade(id, kind, CONTRACT, date, lots, new BigDecimal(price), new BigDecimal(fee), null, null);
    }

    private static EquityProgress start(Book book) {
        return new EquityProgress(7, OPEN_DAY, BigDecimal.ZERO, false, coveredTrades(book, OPEN_DAY, false),
                BigDecimal.ZERO, null, null, false);
    }

    private static MarketDay quote(String close, String settlement) {
        return new MarketDay(MARK_DAY, Map.of(CONTRACT, new Quote(CONTRACT, new BigDecimal(close),
                settlement == null ? null : new BigDecimal(settlement), null, null, null)), Map.of());
    }
}
