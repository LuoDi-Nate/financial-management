package com.family.finance.service.goal;

import com.family.finance.domain.account.AccountType;
import com.family.finance.domain.goal.GoalMetric;
import com.family.finance.factview.AccountPerformance;
import com.family.finance.factview.AccountPeriodFact;
import com.family.finance.factview.CashflowBreakdown;
import com.family.finance.factview.FactFilter;
import com.family.finance.factview.FactSlice;
import com.family.finance.factview.FactViewService;
import com.family.finance.factview.PeriodBalance;
import com.family.finance.domain.period.PeriodType;
import com.family.finance.factview.KpiSnapshot;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * v0.16 · 目标指标聚合口径护栏:金额 Σ、比率价值加权、0 账户走全家、空集安全。
 */
class GoalMetricEvaluatorTest {

    @Test
    void familyReturnIncludesOpenPeriodAndUsesCalendarTimeForAnnualComparison() {
        var facts = mock(FactViewService.class);
        var evaluator = new GoalMetricEvaluator(facts);
        LocalDate open = LocalDate.of(2030, 3, 1);
        var filter = new FactFilter(1, PeriodType.MONTHLY, open.minusMonths(13), open, false, null, "CNY");
        var rows = new ArrayList<AccountPeriodFact>();
        var periods = new ArrayList<Long>();
        for (int i = 0; i < 14; i++) {
            long id = i + 1;
            var row = mock(AccountPeriodFact.class);
            var start = open.minusMonths(13 - i);
            when(row.periodId()).thenReturn(id);
            when(row.periodStart()).thenReturn(start);
            when(row.periodEnd()).thenReturn(start.plusMonths(1).minusDays(1));
            rows.add(row);
            periods.add(id);
        }
        when(facts.cumulativeFamilyTwr(any(), anyList())).thenReturn(new BigDecimal("-0.042"));
        when(facts.balanceAt(any(), anyLong())).thenReturn(
                new PeriodBalance(BigDecimal.TEN, BigDecimal.TEN, BigDecimal.ZERO, BigDecimal.ZERO));
        LocalDate today = open.plusDays(9);
        var shortHistory = new FactSlice(filter, rows.subList(1, 14), periods.subList(1, 14), 14L, periods.subList(1, 13));
        var shortReturn = evaluator.familyReturn(shortHistory, today);
        assertThat(shortReturn.value()).isEqualByComparingTo("-4.20");
        assertThat(shortReturn.returnBasis().label()).isEqualTo("累计收益");
        assertThat(shortReturn.returnBasis().annualized()).isFalse();
        assertThat(shortReturn.returnBasis().through()).isEqualTo(today);
        assertThat(shortReturn.returnBasis().provisional()).isTrue();
        verify(facts).cumulativeFamilyTwr(shortHistory, periods.subList(1, 14));
        var fullHistory = new FactSlice(filter, rows, periods, 14L, periods.subList(0, 13));
        assertThat(evaluator.familyReturn(fullHistory, today).returnBasis().label()).isEqualTo("近一年收益");
        verify(facts).cumulativeFamilyTwr(fullHistory, periods);
        var noHistory = new FactSlice(filter, List.of(rows.getLast()), List.of(14L), 14L, List.of());
        assertThat(evaluator.familyReturn(noHistory, today).value()).isNull();
    }

    @Test
    void savingsRateUsesRecordedCurrentIncomeAndKeepsMissingIncomeUnavailable() {
        var facts = mock(FactViewService.class);
        var evaluator = new GoalMetricEvaluator(facts);
        var slice = new FactSlice(null, List.of(), List.of(1L, 2L), 2L, List.of(1L));
        when(facts.loadCurrentGoalFacts(eq(1L), any(), eq(11), eq(false))).thenReturn(slice);
        when(facts.cashflowBreakdown(slice, 2L)).thenReturn(
                new CashflowBreakdown(BigDecimal.ZERO, BigDecimal.ONE, BigDecimal.ONE.negate()),
                new CashflowBreakdown(new BigDecimal("100"), new BigDecimal("25"), new BigDecimal("75")));
        assertThat(evaluator.evaluate(1, GoalMetric.SAVINGS_RATE, Set.of()).value()).isNull();
        assertThat(evaluator.evaluate(1, GoalMetric.SAVINGS_RATE, Set.of()).value()).isEqualByComparingTo("75");
        verify(facts, never()).savingsRate(any());
    }

    @Test
    void selectedChangeAndDrawdownAreAlreadyPercentages() {
        var account = mock(AccountPerformance.class);
        when(account.accountId()).thenReturn(1L);
        when(account.currentValue()).thenReturn(BigDecimal.TEN);
        when(account.momPct()).thenReturn(new BigDecimal("5.4"));
        when(account.maxDrawdownPct()).thenReturn(new BigDecimal("8.1"));
        var selected = Set.of(1L);
        var performance = List.of(account);
        assertThat(GoalMetricEvaluator.aggregate(GoalMetric.MOM_PCT, selected, performance, null, null, null))
                .isEqualByComparingTo("5.4");
        assertThat(GoalMetricEvaluator.aggregate(GoalMetric.MAX_DRAWDOWN, selected, performance, null, null, null))
                .isEqualByComparingTo("8.1");
    }

    private static AccountPerformance acc(long id, AccountType type, double value, Double xirr) {
        return AccountPerformance.basic(id, "acc" + id, type, "CNY",
                BigDecimal.valueOf(value), xirr == null ? null : BigDecimal.valueOf(xirr), List.of());
    }

    private static KpiSnapshot kpi(double netWorth, double totalAssets, double totalLiab) {
        return new KpiSnapshot(BigDecimal.valueOf(netWorth), BigDecimal.valueOf(totalAssets),
                BigDecimal.valueOf(totalLiab), BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO);
    }

    private final List<AccountPerformance> perf = List.of(
            acc(1, AccountType.CASH, 100, 0.10),
            acc(2, AccountType.STOCK, 300, 0.20),
            acc(3, AccountType.STOCK, 600, null));

    @Test
    void amount_total_sums_selected_accounts() {
        BigDecimal v = GoalMetricEvaluator.aggregate(GoalMetric.AMOUNT_TOTAL, Set.of(1L, 2L),
                perf, kpi(1000, 1000, 0), BigDecimal.ZERO, BigDecimal.ZERO);
        assertThat(v).isEqualByComparingTo("400");
    }

    @Test
    void amount_total_zero_accounts_uses_family_net_worth() {
        BigDecimal v = GoalMetricEvaluator.aggregate(GoalMetric.AMOUNT_TOTAL, Set.of(),
                perf, kpi(1000, 1000, 0), BigDecimal.ZERO, BigDecimal.ZERO);
        assertThat(v).isEqualByComparingTo("1000");
    }

    @Test
    void return_xirr_is_value_weighted_and_pct() {
        // (0.10*100 + 0.20*300) / (100+300) = 0.175 → 17.50%
        BigDecimal v = GoalMetricEvaluator.aggregate(GoalMetric.RETURN_XIRR, Set.of(1L, 2L),
                perf, kpi(1000, 1000, 0), BigDecimal.ZERO, BigDecimal.ZERO);
        assertThat(v).isEqualByComparingTo("17.50");
    }

    @Test
    void return_xirr_zero_accounts_uses_family_twr_pct() {
        BigDecimal v = GoalMetricEvaluator.aggregate(GoalMetric.RETURN_XIRR, null,
                perf, kpi(1000, 1000, 0), BigDecimal.ZERO, new BigDecimal("12.30"));
        assertThat(v).isEqualByComparingTo("12.30");
    }

    @Test
    void share_pct_is_sum_over_net_worth() {
        // (100+300)/1000 = 40%
        BigDecimal v = GoalMetricEvaluator.aggregate(GoalMetric.SHARE_PCT, Set.of(1L, 2L),
                perf, kpi(1000, 1000, 0), BigDecimal.ZERO, BigDecimal.ZERO);
        assertThat(v).isEqualByComparingTo("40.00");
    }

    @Test
    void cash_total_selected_only_cash_accounts() {
        BigDecimal v = GoalMetricEvaluator.aggregate(GoalMetric.CASH_TOTAL, Set.of(1L, 2L),
                perf, kpi(1000, 1000, 0), BigDecimal.ZERO, BigDecimal.ZERO);
        assertThat(v).isEqualByComparingTo("100"); // 只有账户1是 CASH
    }

    @Test
    void empty_perf_is_zero_not_crash() {
        BigDecimal v = GoalMetricEvaluator.aggregate(GoalMetric.AMOUNT_TOTAL, Set.of(9L),
                List.of(), kpi(0, 0, 0), BigDecimal.ZERO, BigDecimal.ZERO);
        assertThat(v).isEqualByComparingTo("0");
    }
}
