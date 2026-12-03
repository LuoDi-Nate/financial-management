package com.family.finance.service.futures;

import static com.family.finance.service.futures.FuturesRoll.*;
import static com.family.finance.service.futures.FuturesRollCalculator.*;
import static org.assertj.core.api.Assertions.*;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class FuturesRollCalculatorTest {
    private static final LocalDate START = LocalDate.of(2026, 11, 23);
    private static final LocalDate NEXT = START.plusDays(1);

    @Test
    void settlementAndCloseAreAlternativesAndComponentsTie() {
        var base = trade(Kind.BASELINE, "IM2612", START, 1, "5880", "0", null, "240000");
        var group = new Group("im", Product.IM, Cycle.QUARTER, List.of(base), null);
        var start = market(START, "5890", "5880", "6000");
        var next = market(NEXT, "5910", "5920", "5980");
        var days = Map.of(START, start, NEXT, next);
        var settled = calculate(group, days, NEXT, Mode.SETTLEMENT).from(START);
        assertThat(settled.knownNet()).isEqualByComparingTo("8000");
        assertThat(settled.index()).isEqualByComparingTo("-4000");
        assertThat(settled.basis()).isEqualByComparingTo("8000");
        assertThat(settled.settlementAdjustment()).isEqualByComparingTo("4000");
        assertThat(calculate(group, days, NEXT, Mode.CLOSE).from(START).knownNet()).isEqualByComparingTo("6000");
        var missingIndex = new MarketDay(NEXT, next.contracts(), Map.of());
        var coverage = calculate(group, Map.of(START, start, NEXT, missingIndex), NEXT, Mode.SETTLEMENT).from(START);
        assertThat(coverage.unallocated()).isEqualByComparingTo("8000");
    }

    @Test
    void separateGroupsTrackPartialCloseAndDoNotBorrowLots() {
        var open = trade(Kind.OPEN, "IM2612", START, 2, "5880", "20", "6000", "480000");
        var close = trade(Kind.CLOSE, "IM2612", NEXT, 1, "5915", "10", "5970", null);
        var plan = new RollPlan("IM2612", "IM2703", NEXT, NEXT, 2, 2, 1, List.of());
        var group = new Group("one", Product.IM, Cycle.QUARTER, List.of(open, close), plan);
        var days = Map.of(START, market(START, "5890", "5880", "6000"), NEXT, market(NEXT, "5910", "5920", "5980"));
        var result = calculate(group, days, NEXT, Mode.SETTLEMENT);
        assertThat(result.positions()).singleElement().satisfies(p -> {
            assertThat(p.lots()).isEqualTo(1);
            assertThat(p.referenceMargin()).isEqualByComparingTo("241632.65");
        });
        assertThat(result.from(START).knownNet()).isEqualByComparingTo("14970");
        assertThat(rollStatus(group)).isEqualTo(new RollStatus(1, 2));
        assertThatThrownBy(() -> validatePositions(group.withTrades(List.of(close))))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void transfersAreIncludedOnceAndDoNotEnterProfit() {
        var book = Book.empty().withStart(START).withOpeningEquity(new BigDecimal("700000")).withOpeningTransferId(1L);
        var funds = List.of(new FuturesRollService.Funding(1, START, new BigDecimal("700000"), true, true),
                new FuturesRollService.Funding(2, NEXT, new BigDecimal("22000"), true, false));
        assertThat(FuturesRollService.estimate(book, Map.of(), funds, START, NEXT, Mode.SETTLEMENT))
                .isEqualByComparingTo("722000");
        assertThat(FuturesRollService.estimate(book, Map.of(), List.of(), START, START, Mode.SETTLEMENT)).isNull();
        assertThat(FuturesRollService.estimate(Book.empty().withStart(START), Map.of(), funds, START, NEXT, Mode.SETTLEMENT)).isNull();
    }

    @Test
    void parsesSeparateExchangePricesAndRejectsDuplicateContracts() {
        String header = "合约代码,今收盘,今结算,前结算,成交量,持仓量\n";
        String line = "IC2612,6024.2,6033.4,6073.2,56,500\n";
        assertThat(FuturesRollMarket.parseExchange(header + line).get("IC2612").previousSettlement())
                .isEqualByComparingTo("6073.2");
        assertThat(FuturesRollMarket.parseExchange(header + line + line)).isEmpty();
    }

    @Test
    void readsIndexCloseForTheRequestedSymbolAndDate() {
        var json = new ObjectMapper();
        byte[] body = """
                {"code":0,"data":{"sh000905":{"day":[
                  ["2026-11-23","5932.57","6128.99"],["2026-11-24","6260.03","6112.43"]
                ]}}}
                """.getBytes(StandardCharsets.UTF_8);
        assertThat(FuturesRollMarket.parseTencent(json, body, "sh000905", NEXT, NEXT))
                .containsExactlyEntriesOf(Map.of(NEXT, decimal("6112.43")));
        assertThat(FuturesRollMarket.parseTencent(json, body, "sh000852", START, NEXT)).isEmpty();
    }

    @Test
    void ranksLatestEligibleContractsAndOnlySuppliesSettlementOnMatchingDate() {
        var quotes = Map.of(
                "IC2611", new Quote("IC2611", null, decimal("6000"), null, 500L, 600L),
                "IC2612", new Quote("IC2612", null, decimal("6010"), null, 50L, 60L),
                "IC2703", new Quote("IC2703", null, decimal("6020"), null, 50L, 70L),
                "IM2612", new Quote("IM2612", null, decimal("6030"), null, 300L, 400L));
        var days = Map.of(START, new MarketDay(START, quotes, Map.of()));

        var exact = FuturesRollMarket.choices(Product.IC, START, days);
        assertThat(exact.contracts()).extracting(FuturesRollMarket.ContractChoice::label)
                .containsExactly("IC2703 · 主力", "IC2612 · 次主力");
        assertThat(exact.contracts().getFirst().settlement()).isEqualByComparingTo("6020");
        var previous = FuturesRollMarket.choices(Product.IC, NEXT, days);
        assertThat(previous.quoteDate()).isEqualTo(START);
        assertThat(previous.contracts()).allSatisfy(candidate -> assertThat(candidate.settlement()).isNull());
    }

    @Test
    void onlyAnExistingPositionCanUseTheMarketSettlementAsItsOpeningPrice() {
        var choice = new FuturesRollMarket.ContractChoice("IC2612", "IC2612", decimal("6020"));
        var opening = trade(Kind.OPEN, "IC2612", START, 1, null, "20", "6050", "240000");
        assertThat(FuturesRollService.openingTrade(opening, choice)).isEqualTo(opening);
        var baseline = trade(Kind.BASELINE, "IC2612", START, 1, null, null, null, "240000");
        var filled = FuturesRollService.openingTrade(baseline, choice);
        assertThat(filled.price()).isEqualByComparingTo("6020");
        assertThat(filled.referenceMargin()).isEqualByComparingTo("240000");
        assertThatThrownBy(() -> FuturesRollService.openingTrade(baseline,
                new FuturesRollMarket.ContractChoice("IC2612", "IC2612", null)))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("起算结算价");
    }

    @Test
    void listsExpectedMonthsThroughExpiryAndAcrossTheYearWithoutInventingPricesOrRanking() {
        var expiry = LocalDate.of(2026, 12, 18);
        var before = FuturesRollMarket.choices(Product.IC, expiry, Map.of());
        assertThat(before.quoteDate()).isNull();
        assertThat(before.contracts()).extracting(FuturesRollMarket.ContractChoice::code)
                .containsExactly("IC2612", "IC2701", "IC2703", "IC2706");
        var after = FuturesRollMarket.choices(Product.IM, expiry.plusDays(1), Map.of());
        assertThat(after.contracts()).extracting(FuturesRollMarket.ContractChoice::label)
                .containsExactly("IM2701", "IM2702", "IM2703", "IM2706");
        assertThat(after.contracts()).allSatisfy(c -> assertThat(c.settlement()).isNull());
        assertThat(FuturesRollMarket.choices(Product.IM, LocalDate.of(2022, 7, 21), Map.of()).contracts()).isEmpty();
    }

    private static Trade trade(Kind kind, String code, LocalDate day, int lots, String price, String fee,
                               String index, String margin) {
        return new Trade(code + day + kind, kind, code, day, lots, decimal(price), decimal(fee), decimal(index), decimal(margin));
    }

    private static MarketDay market(LocalDate date, String close, String settlement, String index) {
        return new MarketDay(date, Map.of("IM2612", new Quote("IM2612", decimal(close), decimal(settlement), null, 100L, 100L)),
                Map.of(Product.IM, decimal(index)));
    }

    private static BigDecimal decimal(String value) { return value == null ? null : new BigDecimal(value); }
}
