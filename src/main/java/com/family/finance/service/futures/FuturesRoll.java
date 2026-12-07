package com.family.finance.service.futures;

import lombok.With;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

public final class FuturesRoll {
    private FuturesRoll() {}

    public enum Product {
        IF("沪深300", "000300", 300, LocalDate.of(2010, 4, 16)),
        IC("中证500", "000905", 200, LocalDate.of(2015, 4, 16)),
        IM("中证1000", "000852", 200, LocalDate.of(2022, 7, 22));

        public final String label;
        public final String indexCode;
        public final int multiplier;
        final LocalDate firstTrade;

        Product(String label, String indexCode, int multiplier, LocalDate firstTrade) {
            this.label = label;
            this.indexCode = indexCode;
            this.multiplier = multiplier;
            this.firstTrade = firstTrade;
        }

        public boolean accepts(String contract) {
            return contract != null && contract.matches(name() + "[0-9]{2}(0[1-9]|1[0-2])");
        }
    }

    public enum Cycle {
        MONTH("隔月滚"), QUARTER("隔Q滚"), CUSTOM("自选");

        public final String label;
        Cycle(String label) { this.label = label; }
    }

    public enum Kind {
        OPEN("开仓"), CLOSE("平仓"), DELIVERY("交割"), BASELINE("接入已有仓");

        public final String label;
        Kind(String label) { this.label = label; }

        public boolean exits() { return this == CLOSE || this == DELIVERY; }
    }

    public enum Mode { SETTLEMENT, CLOSE }

    public record Trade(String id, Kind kind, String contract, LocalDate date, int lots, BigDecimal price,
                        BigDecimal fee, BigDecimal index, BigDecimal referenceMargin) {}

    public record RollPlan(String oldContract, String targetContract, LocalDate deadline, LocalDate plannedDate,
                           int closeLots, int targetLots, int originalCount, List<LocalDate> sessions) {
        public RollPlan { sessions = sessions == null ? List.of() : List.copyOf(sessions); }
    }

    @With
    public record Group(String id, Product product, Cycle cycle, List<Trade> trades, RollPlan plan) {
        public Group { trades = List.copyOf(trades); }
    }

    public record BrokerDay(LocalDate date, BigDecimal equity, BigDecimal margin, BigDecimal available,
                            BigDecimal orderMargin, boolean wholeAccount, BigDecimal missingNetFunding) {}

    public record Setup(Product product, Cycle cycle, BigDecimal settlement, String contract) {}

    @With
    public record Book(LocalDate start, BigDecimal openingEquity, Long openingTransferId, boolean completeCoverage,
                       boolean remindersPaused, BigDecimal lowFunds, List<Group> groups, List<BrokerDay> brokerDays,
                       Map<LocalDate, Long> adoptedPeriods, Map<Long, LocalDate> fundingDates, Setup setup) {
        public Book {
            groups = List.copyOf(groups);
            brokerDays = List.copyOf(brokerDays);
            adoptedPeriods = Map.copyOf(adoptedPeriods);
            fundingDates = Map.copyOf(fundingDates);
        }

        public static Book empty() {
            return new Book(null, null, null, false, false, null, List.of(), List.of(), Map.of(), Map.of(), null);
        }

        public boolean started() { return start != null || setup != null; }
    }

    public record Quote(String contract, BigDecimal close, BigDecimal settlement, BigDecimal previousSettlement,
                        Long volume, Long openInterest) {}

    public record MarketDay(LocalDate date, Map<String, Quote> contracts, Map<Product, BigDecimal> indices) {
        public MarketDay {
            contracts = Map.copyOf(contracts);
            indices = Map.copyOf(indices);
        }
    }
}
