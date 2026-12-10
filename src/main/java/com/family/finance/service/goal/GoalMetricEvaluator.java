package com.family.finance.service.goal;

import com.family.finance.domain.account.AccountType;
import com.family.finance.domain.goal.GoalMetric;
import com.family.finance.factview.AccountPerformance;
import com.family.finance.factview.AccountPeriodFact;
import com.family.finance.factview.FactSlice;
import com.family.finance.factview.FactViewService;
import com.family.finance.factview.KpiSnapshot;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * v0.16 · 目标追踪指标求值:把「一组账户(0..N)的某指标」算成一个当前值。
 *
 * <p>口径(TDD 决策 B/C):金额类 Σ;比率类按当前价值加权(近似,非严格组合 TWR);
 * 0 账户 = 全家(取 KPI / familyTwr / savingsRate)。比率类返回<b>百分数</b>(12.3 = 12.3%),
 * 金额类返回本位币金额。空安全:缺值当 0(比率加权时跳过缺值项)。</p>
 */
@Component
@RequiredArgsConstructor
public class GoalMetricEvaluator {

    private final FactViewService factView;

    public record Reading(BigDecimal value, ReturnBasis returnBasis) { }
    public record ReturnBasis(String label, String scope, LocalDate through, boolean annualized, boolean provisional) {
        public String asOfLabel() {
            return through == null ? "" : "截至 " + through + (provisional ? " · 账期未定稿" : "");
        }
    }

    public Reading evaluate(long familyId, GoalMetric metric, Set<Long> accountIds) {
        LocalDate today = LocalDate.now();
        boolean isReturn = metric == GoalMetric.RETURN_XIRR || metric == GoalMetric.RETURN_BASE;
        FactSlice slice = factView.loadCurrentGoalFacts(familyId, today, isReturn ? 13 : 11, false);
        boolean whole = accountIds == null || accountIds.isEmpty();
        if (isReturn) {
            return whole ? familyReturn(slice, today) : selectedReturn(slice, metric, accountIds, today);
        }
        if (metric == GoalMetric.SAVINGS_RATE) {
            var flow = factView.cashflowBreakdown(slice, slice.lastPeriodId());
            BigDecimal rate = flow.income().signum() <= 0 ? null
                    : pct(flow.netInflow().divide(flow.income(), 6, RoundingMode.HALF_EVEN));
            return new Reading(rate, null);
        }
        List<AccountPerformance> perf = factView.accountPerformance(slice);
        return new Reading(aggregate(metric, accountIds, perf, factView.kpis(slice), null, null), null);
    }

    Reading familyReturn(FactSlice slice, LocalDate today) {
        var periods = slice.periodIds();
        Map<Long, LocalDate> ends = slice.rows().stream().collect(Collectors.toMap(
                AccountPeriodFact::periodId, AccountPeriodFact::periodEnd, (a, b) -> a));
        LocalDate through = through(ends.get(slice.lastPeriodId()), today);
        int from = 0;
        if (through != null) {
            LocalDate yearAgo = through.minusYears(1);
            while (from + 1 < periods.size() && !ends.get(periods.get(from + 1)).isAfter(yearAgo)) from++;
        }
        var ids = periods.subList(from, periods.size());
        var cumulative = ids.size() < 2 ? null : factView.cumulativeFamilyTwr(slice, ids);
        boolean annual = cumulative != null && !through.isBefore(ends.get(ids.getFirst()).plusYears(1))
                && hasContinuousReturns(slice, ids, ends);
        return new Reading(cumulative == null ? null : pct(cumulative),
                new ReturnBasis(annual ? "近一年收益" : "累计收益", "全家 · 时间加权", through, annual,
                        provisional(slice)));
    }

    private boolean hasContinuousReturns(FactSlice slice, List<Long> ids, Map<Long, LocalDate> ends) {
        for (int i = 0; i < ids.size() - 1; i++) {
            Long first = ids.get(i);
            Long next = ids.get(i + 1);
            if (!ends.get(first).plusDays(1).equals(slice.periodStartOf(next))
                    || factView.balanceAt(slice, first).netWorth().signum() <= 0) return false;
        }
        return true;
    }

    private static boolean provisional(FactSlice slice) {
        return slice.lastPeriodId() != null && !slice.closedPeriodIds().contains(slice.lastPeriodId());
    }

    private static LocalDate through(LocalDate periodEnd, LocalDate today) {
        return periodEnd != null && periodEnd.isAfter(today) ? today : periodEnd;
    }

    private Reading selectedReturn(FactSlice slice, GoalMetric metric, Set<Long> ids, LocalDate today) {
        Getter rate = metric == GoalMetric.RETURN_XIRR ? AccountPerformance::xirr : AccountPerformance::returnBase;
        var selected = factView.accountPerformance(slice).stream().filter(a -> ids.contains(a.accountId()))
                .filter(a -> rate.get(a) != null && nz(a.currentValue()).signum() != 0).toList();
        var annual = selected.stream().filter(a -> a.monthsHeld() >= 12).toList();
        var cumulative = selected.stream().filter(a -> a.monthsHeld() < 12).toList();
        if (!annual.isEmpty() && !cumulative.isEmpty()) {
            return new Reading(null, new ReturnBasis("账户收益", "所选账户的累计与年化收益分别统计", null, false, false));
        }
        boolean comparable = !annual.isEmpty() && annual.stream().allMatch(a ->
                !a.sparkline().getLast().periodStart().isBefore(a.sparkline().getFirst().periodStart().plusYears(1)));
        String label = !annual.isEmpty() ? "年化收益（加权）" : "累计收益（加权）";
        var last = slice.rows().stream().filter(r -> ids.contains(r.accountId()) && r.endBalanceBase() != null)
                .map(AccountPeriodFact::periodEnd).max(LocalDate::compareTo)
                .map(date -> through(date, today)).orElse(null);
        return new Reading(selected.isEmpty() ? null : pct(weighted(selected, rate)),
                new ReturnBasis(label, "所选账户 · 按余额加权", last, comparable, provisional(slice)));
    }

    /**
     * 纯聚合(单测入口 · 无 IO)。比率入参 savingsRatePct/familyTwrPct 已是百分数口径。
     */
    public static BigDecimal aggregate(GoalMetric metric, Set<Long> accountIds,
                                       List<AccountPerformance> perf, KpiSnapshot kpi,
                                       BigDecimal savingsRatePct, BigDecimal familyTwrPct) {
        boolean whole = accountIds == null || accountIds.isEmpty();
        List<AccountPerformance> sel = whole ? perf
                : perf.stream().filter(a -> accountIds.contains(a.accountId())).toList();
        return switch (metric) {
            case AMOUNT_TOTAL -> whole ? nz(kpi.netWorth()) : sum(sel, AccountPerformance::currentValue);
            case CASH_TOTAL -> whole ? nz(kpi.liquidAssets())
                    : sum(cashOnly(sel), AccountPerformance::currentValue);
            case NET_PRINCIPAL -> sum(sel, AccountPerformance::netPrincipal);
            case CUM_PNL -> sum(sel, AccountPerformance::cumPnl);
            case PERIOD_PNL -> whole ? nz(kpi.liveMonthlyPnlAmount()) : sum(sel, AccountPerformance::latestPnl);
            case TOTAL_ASSETS -> whole ? nz(kpi.totalAssets()) : sumPositive(sel);
            case TOTAL_LIAB -> whole ? nz(kpi.totalLiabilities()) : sumLiabilities(sel);
            case RETURN_XIRR -> whole ? nz(familyTwrPct) : pct(weighted(sel, AccountPerformance::xirr));
            case RETURN_BASE -> whole ? nz(familyTwrPct) : pct(weighted(sel, AccountPerformance::returnBase));
            case SHARE_PCT -> whole ? new BigDecimal("100")
                    : ratioPct(sum(sel, AccountPerformance::currentValue), kpi.netWorth());
            case MOM_PCT -> whole ? pct(kpi.netWorthDeltaPct()) : weighted(sel, AccountPerformance::momPct);
            case SAVINGS_RATE -> nz(savingsRatePct);
            case MAX_DRAWDOWN -> weighted(sel, AccountPerformance::maxDrawdownPct);
            case EMERGENCY_MONTHS -> nz(kpi.emergencyFundMonths());
        };
    }

    // ---------- 聚合原语 ----------

    private static List<AccountPerformance> cashOnly(List<AccountPerformance> l) {
        return l.stream().filter(a -> a.accountType() == AccountType.CASH).toList();
    }

    private interface Getter { BigDecimal get(AccountPerformance a); }

    private static BigDecimal sum(List<AccountPerformance> l, Getter g) {
        BigDecimal s = BigDecimal.ZERO;
        for (AccountPerformance a : l) s = s.add(nz(g.get(a)));
        return s;
    }

    /** 只加正值(总资产:剔除贷款等负值)。 */
    private static BigDecimal sumPositive(List<AccountPerformance> l) {
        BigDecimal s = BigDecimal.ZERO;
        for (AccountPerformance a : l) { BigDecimal v = nz(a.currentValue()); if (v.signum() > 0) s = s.add(v); }
        return s;
    }

    /** 负债:取负值账户绝对值之和(贷款类)。 */
    private static BigDecimal sumLiabilities(List<AccountPerformance> l) {
        BigDecimal s = BigDecimal.ZERO;
        for (AccountPerformance a : l) { BigDecimal v = nz(a.currentValue()); if (v.signum() < 0) s = s.add(v.abs()); }
        return s;
    }

    /** 价值加权平均:Σ(v_i·w_i)/Σw_i,w_i=|currentValue|;缺值项跳过。 */
    private static BigDecimal weighted(List<AccountPerformance> l, Getter g) {
        BigDecimal num = BigDecimal.ZERO, den = BigDecimal.ZERO;
        for (AccountPerformance a : l) {
            BigDecimal v = g.get(a);
            if (v == null) continue;
            BigDecimal w = nz(a.currentValue()).abs();
            num = num.add(v.multiply(w));
            den = den.add(w);
        }
        return den.signum() == 0 ? BigDecimal.ZERO : num.divide(den, 6, RoundingMode.HALF_EVEN);
    }

    // ---------- 单位换算 ----------

    /** 比率(0.123)→ 百分数(12.3);null→0。 */
    private static BigDecimal pct(BigDecimal ratio) {
        return ratio == null ? BigDecimal.ZERO : ratio.multiply(new BigDecimal("100")).setScale(2, RoundingMode.HALF_EVEN);
    }

    private static BigDecimal ratioPct(BigDecimal part, BigDecimal whole) {
        if (part == null || whole == null || whole.signum() == 0) return BigDecimal.ZERO;
        return part.multiply(new BigDecimal("100")).divide(whole, 2, RoundingMode.HALF_EVEN);
    }

    private static BigDecimal nz(BigDecimal v) { return v == null ? BigDecimal.ZERO : v; }
}
