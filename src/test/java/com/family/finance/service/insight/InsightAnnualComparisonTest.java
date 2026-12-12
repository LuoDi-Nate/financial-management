package com.family.finance.service.insight;

import com.family.finance.domain.period.PeriodType;
import com.family.finance.factview.FactFilter;
import com.family.finance.factview.FactSlice;
import com.family.finance.factview.FactViewService;
import com.family.finance.factview.PeriodBalance;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.stream.LongStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

class InsightAnnualComparisonTest {
    private final FactViewService facts = mock(FactViewService.class);
    private final AssetInsightService insights = new AssetInsightService(facts, null, null, null, null, null);
    private final LocalDate end = LocalDate.of(2028, 3, 1);
    private final FactFilter filter = new FactFilter(1, PeriodType.MONTHLY, end.minusMonths(12), end, false, null, "CNY");

    private FactSlice history(int count) {
        var slice = mock(FactSlice.class);
        when(slice.filter()).thenReturn(filter);
        when(slice.closedPeriodIds()).thenReturn(LongStream.rangeClosed(1, count).boxed().toList());
        when(slice.periodStartOf(anyLong())).thenAnswer(i -> end.minusMonths(count - (Long)i.getArgument(0)));
        when(facts.balanceAt(eq(slice), anyLong())).thenReturn(
                new PeriodBalance(BigDecimal.TEN, BigDecimal.TEN, BigDecimal.ZERO, BigDecimal.ZERO));
        return slice;
    }

    @Test
    void twelveBalancesDoNotCoverAYear() {
        var slice = history(12);
        when(facts.load(filter)).thenReturn(slice);
        assertThat(insights.annualReturnPercent(slice)).isNull();
        verify(facts, never()).cumulativeFamilyTwr(any(), anyList());
    }

    @Test
    void comparesLoanAprWithPercentNotFraction() {
        var slice = history(13);
        when(facts.cumulativeFamilyTwr(slice, slice.closedPeriodIds())).thenReturn(new BigDecimal("0.048"));
        assertThat(insights.annualReturnPercent(slice)).isEqualByComparingTo("4.8");
        when(slice.periodStartOf(2L)).thenReturn(end.minusMonths(9));
        assertThat(insights.annualReturnPercent(slice)).isNull();
    }
}
