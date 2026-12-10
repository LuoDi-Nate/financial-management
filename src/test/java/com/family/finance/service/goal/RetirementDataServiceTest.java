package com.family.finance.service.goal;

import com.family.finance.domain.account.*;
import com.family.finance.domain.family.Family;
import com.family.finance.domain.fx.FxRate;
import com.family.finance.domain.goal.RetirementPlan;
import com.family.finance.domain.period.PeriodType;
import com.family.finance.domain.snapshot.PeriodSnapshot;
import com.family.finance.factview.*;
import com.family.finance.repository.*;
import com.family.finance.service.expense.ExpenseLedgerService;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class RetirementDataServiceTest {
    private final FactViewService facts = mock(FactViewService.class);
    private final FamilyMapper families = mock(FamilyMapper.class);
    private final AccountMapper accounts = mock(AccountMapper.class);
    private final SnapshotMapper snapshots = mock(SnapshotMapper.class);
    private final FxMapper rates = mock(FxMapper.class);
    private final RetirementSourceMapper source = mock(RetirementSourceMapper.class);
    private final ExpenseLedgerService expenses = mock(ExpenseLedgerService.class);
    private final MacroBenchmarkMapper macro = mock(MacroBenchmarkMapper.class);
    private final RetirementDataService service = new RetirementDataService(facts,families,accounts,snapshots,rates,source,expenses,macro);
    private final Map<Long, ExpenseLedgerService.RetirementBudget> budgets = new LinkedHashMap<>();
    private final List<RetirementSourceMapper.Presence> presence = new ArrayList<>();
    private final LocalDate today = LocalDate.of(2026,11,4);
    private final FactSlice currentFacts = mock(FactSlice.class);

    private RetirementPlan setup(Long... ids) {
        when(families.findById(1)).thenReturn(Optional.of(Family.builder().id(1L).baseCurrency("CNY").periodType(PeriodType.MONTHLY).build()));
        var slice = currentFacts;
        when(facts.loadCurrentGoalFacts(eq(1L), eq(today), anyInt(), eq(true))).thenReturn(slice);
        when(slice.closedPeriodIds()).thenReturn(List.of(ids));
        when(slice.lastPeriodId()).thenReturn(11L); when(slice.rows()).thenReturn(List.of());
        when(slice.periodStartOf(11L)).thenReturn(LocalDate.of(2026,11,1));
        for (Long id : ids) {
            when(slice.periodStartOf(id)).thenReturn(LocalDate.of(2026,id.intValue(),1));
            when(facts.cashflowBreakdown(slice,id)).thenReturn(new CashflowBreakdown(BigDecimal.ZERO,BigDecimal.ZERO,BigDecimal.ZERO));
        }
        when(source.presence(eq(1L),any())).thenReturn(presence);
        when(expenses.retirementBudget(eq(1L),any(),any(),anyBoolean(),any())).thenReturn(budgets);
        var p = new RetirementPlan(); p.setPriceDate(today); p.setInflationPct(BigDecimal.ZERO); return p;
    }
    private void month(long id, String income, String expense, int incomeFields, int incomeRows) {
        presence.add(new RetirementSourceMapper.Presence(id,incomeFields,1,incomeRows,0,2));
        budgets.put(id,new ExpenseLedgerService.RetirementBudget(new BigDecimal(expense),BigDecimal.ZERO,"测试来源",false));
        when(facts.cashflowBreakdown(currentFacts,id)).thenReturn(new CashflowBreakdown(new BigDecimal(income),new BigDecimal(expense),new BigDecimal(income).subtract(new BigDecimal(expense))));
    }
    private AccountPeriodFact balance(long accountId, String amount) {
        var row=mock(AccountPeriodFact.class);when(row.periodId()).thenReturn(11L);when(row.accountId()).thenReturn(accountId);
        when(row.endBalanceOrig()).thenReturn(new BigDecimal(amount));when(row.endBalanceBase()).thenReturn(new BigDecimal(amount));
        when(row.fxToBase()).thenReturn(BigDecimal.ONE);return row;
    }
    @Test void oldPmcAndNewAccountIncomeUseSameSettledWindow() {
        var p = setup(7L,8L,10L); month(7,"10000","4000",1,0); month(8,"12000","6000",0,2); month(10,"14000","7000",0,1);
        var result = service.load(1,p,today);
        assertThat(result.suggestedContribution()).isEqualByComparingTo("6000");
        assertThat(result.suggestedExpense()).isEqualByComparingTo("5666.67");
        assertThat(result.months()).extracting(RetirementDataService.Month::id).containsExactly(7L,8L,10L);
        verify(facts,never()).loadDefault(anyLong());
    }
    @Test void realZeroEntersDenominatorWhileMissingMonthDoesNot() {
        var p = setup(7L,8L,9L,10L); month(7,"0","0",1,0); month(8,"600","300",0,1); month(10,"900","600",0,1);
        var result = service.load(1,p,today);
        assertThat(result.suggestedExpense()).isEqualByComparingTo("300");
        assertThat(result.months().get(0).consumption()).isZero();
        assertThat(result.months().get(2).consumption()).isNull();
    }
    @Test void refundsRemainNegativeAndRequireExplicitBudget() {
        var p = setup(7L,8L,9L); month(7,"100","-50",0,1); month(8,"100","100",0,1); month(9,"100","100",0,1);
        var result = service.load(1,p,today);
        assertThat(result.months().getFirst().consumption()).isNegative();
        assertThat(result.suggestedExpense()).isNull(); assertThat(result.budgetNotes()).isNotEmpty();
    }
    @Test void fullZeroCompletionIsVisibleButUnfilledClosedMonthStaysMissing() {
        var p = setup(7L,8L); presence.add(new RetirementSourceMapper.Presence(7L,0,0,0,2,2));
        var result = service.load(1,p,today);
        assertThat(result.months().get(0).complete()).isTrue(); assertThat(result.months().get(0).consumption()).isZero();
        assertThat(result.months().get(1).complete()).isFalse(); assertThat(result.months().get(1).consumption()).isNull();
    }
    @Test void lostSelectionNeverTurnsIntoAllFamilyAssets() {
        var p = setup(); p.getAccountIds().add(99L);
        var result = service.load(1,p,today);
        assertThat(result.selectedAssets()).isZero(); assertThat(result.problems()).anyMatch(s -> s.contains("已归档或删除"));
    }
    @Test void fxSupportsInverseAndCrossRatesAndNeverAssumesOne() {
        var fx = List.of(FxRate.builder().baseCurrency("CNY").quoteCurrency("USD").rate(new BigDecimal("0.125")).build(),
                FxRate.builder().baseCurrency("CNY").quoteCurrency("HKD").rate(new BigDecimal("1.1")).build());
        assertThat(RetirementDataService.factor("USD","CNY",fx)).isEqualByComparingTo("8");
        assertThat(RetirementDataService.factor("USD","HKD",fx)).isEqualByComparingTo("8.8");
        assertThat(RetirementDataService.factor("JPY","CNY",fx)).isNull();
    }
    @Test void assetEligibilityDoesNotIncludeHomeOrInsurance() {
        assertThat(RetirementDataService.eligible(AccountType.CASH)).isTrue(); assertThat(RetirementDataService.eligible(AccountType.FUND)).isTrue();
        assertThat(RetirementDataService.eligible(AccountType.FUTURES)).isTrue();
        assertThat(RetirementDataService.eligible(AccountType.PROPERTY)).isFalse(); assertThat(RetirementDataService.eligible(AccountType.INSURANCE)).isFalse();
    }
    @Test void openPeriodUsesCarriedBalanceWithoutBecomingAConfigurationOrRuntimeError() {
        var p=setup();p.setVersion(2);p.setScopeMode("FAMILY_FINANCIAL");
        var cash=Account.builder().id(99L).familyId(1L).displayName("合成现金").type(AccountType.CASH).currency("CNY").build();
        when(accounts.findActiveByFamily(1)).thenReturn(List.of(cash));
        var row=mock(AccountPeriodFact.class);when(row.periodId()).thenReturn(11L);when(row.accountId()).thenReturn(99L);
        when(row.endBalanceOrig()).thenReturn(new BigDecimal("500"));when(row.endBalanceBase()).thenReturn(new BigDecimal("500"));when(row.fxToBase()).thenReturn(BigDecimal.ONE);
        when(currentFacts.rows()).thenReturn(List.of(row));
        when(source.balanceSources(1,today)).thenReturn(List.of(new RetirementSourceMapper.BalanceSource(99L,LocalDate.of(2026,10,1),null,"MANUAL")));
        var result=service.load(1,p,today);
        assertThat(result.selectedAssets()).isEqualByComparingTo("500");
        assertThat(result.debt()).isZero();assertThat(result.problems()).isEmpty();
        assertThat(result.assets().getFirst().note()).contains("沿用最近已知余额","2026-10-01");
        when(currentFacts.rows()).thenReturn(List.of());when(source.balanceSources(1,today)).thenReturn(List.of());
        var unknown=service.load(1,p,today);
        assertThat(unknown.selectedAssets()).isZero();assertThat(unknown.debt()).isZero();
        assertThat(unknown.sources().householdNetWorth()).isZero();
        assertThat(unknown.assets().getFirst().original()).isNull();assertThat(unknown.assets().getFirst().amount()).isNull();
        assertThat(unknown.problems()).contains("合成现金:尚未登记余额,当前按已有账面金额汇总");
        verify(snapshots,times(2)).findByPeriod(1,11L);verifyNoMoreInteractions(snapshots);
    }
    @Test void currentCarriedAndUnrecordedAccountsSumOnlyKnownAmountsAndRefreshOnRead() {
        var p=setup();p.setVersion(2);p.getAccountIds().addAll(List.of(99L,100L,101L));
        var current=Account.builder().id(99L).familyId(1L).displayName("合成当期现金").type(AccountType.CASH).currency("CNY").build();
        var carried=Account.builder().id(100L).familyId(1L).displayName("合成沿用基金").type(AccountType.FUND).currency("CNY").build();
        var empty=Account.builder().id(101L).familyId(1L).displayName("合成空账户").type(AccountType.CASH).currency("CNY").build();
        var loan=Account.builder().id(102L).familyId(1L).displayName("合成贷款").type(AccountType.LOAN).currency("CNY").build();
        when(accounts.findActiveByFamily(1)).thenReturn(List.of(current,carried,empty,loan));
        var currentRow=balance(99L,"1000000");var carriedRow=balance(100L,"2000000");
        when(currentFacts.rows()).thenReturn(List.of(currentRow,carriedRow));
        var currentSnapshot=PeriodSnapshot.builder().accountId(99L).periodId(11L).endBalance(new BigDecimal("1000000"))
                .submittedAt(today.atStartOfDay()).sourceTag("MANUAL").build();
        when(snapshots.findByPeriod(1,11L)).thenReturn(List.of(currentSnapshot));
        var currentSource=new RetirementSourceMapper.BalanceSource(99L,today.withDayOfMonth(1),today.atStartOfDay(),"MANUAL");
        var carriedSource=new RetirementSourceMapper.BalanceSource(100L,LocalDate.of(2026,10,1),LocalDate.of(2026,10,31).atStartOfDay(),"MANUAL");
        when(source.balanceSources(1,today)).thenReturn(List.of(currentSource,carriedSource));

        var initial=service.load(1,p,today);
        assertThat(initial.selectedAssets()).isEqualByComparingTo("3000000");assertThat(initial.debt()).isZero();
        assertThat(initial.sources().householdNetWorth()).isEqualByComparingTo("3000000");
        assertThat(initial.sources().accountIds()).containsExactlyInAnyOrder(99L,100L,101L);
        assertThat(initial.assets()).filteredOn(a->a.id().equals(99L)).singleElement().satisfies(a->{
            assertThat(a.amount()).isEqualByComparingTo("1000000");assertThat(a.note()).doesNotContain("沿用最近已知余额");
        });
        assertThat(initial.assets()).filteredOn(a->a.id().equals(100L)).singleElement().satisfies(a->{
            assertThat(a.amount()).isEqualByComparingTo("2000000");assertThat(a.note()).contains("沿用最近已知余额","2026-10-01");
        });
        assertThat(initial.assets()).filteredOn(a->a.id().equals(101L)).singleElement().satisfies(a->{
            assertThat(a.selected()).isTrue();assertThat(a.original()).isNull();assertThat(a.amount()).isNull();assertThat(a.recordedAt()).isNull();
        });
        assertThat(initial.assets()).filteredOn(RetirementDataService.Asset::liability).singleElement().satisfies(a->assertThat(a.amount()).isNull());
        assertThat(initial.problems()).contains("合成空账户:尚未登记余额,当前按已有账面金额汇总","合成贷款:尚未登记余额,当前按已有账面金额汇总");

        when(currentRow.endBalanceOrig()).thenReturn(new BigDecimal("1100000"));when(currentRow.endBalanceBase()).thenReturn(new BigDecimal("1100000"));
        currentSnapshot.setEndBalance(new BigDecimal("1100000"));
        var refreshed=service.load(1,p,today);
        assertThat(refreshed.selectedAssets()).isEqualByComparingTo("3100000");
        assertThat(refreshed.sources().householdNetWorth()).isEqualByComparingTo("3100000");
        assertThat(refreshed.assets()).filteredOn(a->a.id().equals(101L)).singleElement().satisfies(a->assertThat(a.amount()).isNull());
        assertThat(initial.selectedAssets()).isEqualByComparingTo("3000000");

        // 模拟用户另行登记后,下一次只读加载应立即包含新增账面金额。
        var addedRow=balance(101L,"400000");
        when(currentFacts.rows()).thenReturn(List.of(currentRow,carriedRow,addedRow));
        var addedSnapshot=PeriodSnapshot.builder().accountId(101L).periodId(11L).endBalance(new BigDecimal("400000"))
                .submittedAt(today.atStartOfDay()).sourceTag("MANUAL").build();
        when(snapshots.findByPeriod(1,11L)).thenReturn(List.of(currentSnapshot,addedSnapshot));
        when(source.balanceSources(1,today)).thenReturn(List.of(currentSource,carriedSource,
                new RetirementSourceMapper.BalanceSource(101L,today.withDayOfMonth(1),today.atStartOfDay(),"MANUAL")));
        var registered=service.load(1,p,today);
        assertThat(registered.selectedAssets()).isEqualByComparingTo("3500000");assertThat(registered.debt()).isZero();
        assertThat(registered.sources().householdNetWorth()).isEqualByComparingTo("3500000");
        assertThat(registered.assets()).filteredOn(a->a.id().equals(101L)).singleElement().satisfies(a->assertThat(a.amount()).isEqualByComparingTo("400000"));
        assertThat(registered.assets()).filteredOn(RetirementDataService.Asset::liability).singleElement().satisfies(a->assertThat(a.amount()).isNull());
        assertThat(registered.problems()).containsExactly("合成贷款:尚未登记余额,当前按已有账面金额汇总");
        verify(snapshots,times(3)).findByPeriod(1,11L);verifyNoMoreInteractions(snapshots);
    }
    @Test void weeklyPeriodCannotBeSilentlyTreatedAsMonthlyContribution() {
        var p = setup(7L,8L,9L); month(7,"1000","100",0,1); month(8,"1000","100",0,1); month(9,"1000","100",0,1);
        when(families.findById(1)).thenReturn(Optional.of(Family.builder().id(1L).baseCurrency("CNY").periodType(PeriodType.WEEKLY).build()));
        var result = service.load(1,p,today);
        assertThat(result.suggestedExpense()).isNull(); assertThat(result.suggestedContribution()).isNull();
        assertThat(result.budgetNotes()).anyMatch(s -> s.contains("周账期"));
    }
    @Test void unsplitTotalContainingPotentialRepaymentsCannotBecomeAutomaticLivingBudget() {
        var p = setup(7L,8L,9L); month(7,"1000","100",1,0); month(8,"1000","100",0,1); month(9,"1000","100",0,1);
        budgets.put(7L,new ExpenseLedgerService.RetirementBudget(new BigDecimal("100"),BigDecimal.ZERO,"家庭总额",true));
        var result = service.load(1,p,today);
        assertThat(result.suggestedExpense()).isNull(); assertThat(result.budgetNotes()).anyMatch(s -> s.contains("还款与消费"));
        assertThat(result.suggestedContribution()).isEqualByComparingTo("900");
    }
    @Test void revisionTwoUsesActualMonthlyAmountsAndExcludesOnlyUnusableMonth() {
        var p=setup(6L,7L,8L,9L,10L);p.setVersion(2);p.setInflationPct(new BigDecimal("15"));
        month(6,"1000","100",1,0);month(7,"1000","100",0,1);month(8,"1000","100",0,1);month(9,"1000","100",0,1);
        budgets.put(6L,new ExpenseLedgerService.RetirementBudget(new BigDecimal("100"),BigDecimal.ZERO,"家庭总额",true));
        var result=service.load(1,p,today);
        assertThat(result.suggestedExpense()).isEqualByComparingTo("100");
        assertThat(result.sources().budgetPeriods()).containsExactly(7L,8L,9L);
        assertThat(result.months().getFirst().consumption()).isNull();
    }
    @Test void revisionTwoRetainsRealRefundsInTheMeanWhileMissingMonthStaysMissing() {
        var p=setup(7L,8L,9L,10L);p.setVersion(2);
        month(7,"100","-50",0,1);month(8,"100","100",0,1);month(9,"100","100",0,1);
        var result=service.load(1,p,today);assertThat(result.suggestedExpense()).isEqualByComparingTo("50");
        assertThat(result.sources().budgetPeriods()).containsExactly(7L,8L,9L);assertThat(result.months().getLast().consumption()).isNull();
    }
    @Test void householdRuleIncludesNewFinancialAccountWhileCustomEmptyStaysEmpty() {
        var p=setup();p.setVersion(2);p.setScopeMode("FAMILY_FINANCIAL");
        var cash=Account.builder().id(99L).familyId(1L).displayName("新增现金").type(AccountType.CASH).currency("CNY").build();
        when(accounts.findActiveByFamily(1)).thenReturn(List.of(cash));
        var row=mock(AccountPeriodFact.class);when(row.periodId()).thenReturn(11L);when(row.accountId()).thenReturn(99L);
        when(row.endBalanceOrig()).thenReturn(new BigDecimal("500"));when(row.endBalanceBase()).thenReturn(new BigDecimal("500"));when(row.fxToBase()).thenReturn(BigDecimal.ONE);
        var archived=mock(AccountPeriodFact.class);when(archived.periodId()).thenReturn(11L);when(archived.accountId()).thenReturn(98L);
        when(archived.endBalanceBase()).thenReturn(new BigDecimal("1000000"));
        when(currentFacts.rows()).thenReturn(List.of(row,archived));
        var household=service.load(1,p,today);
        assertThat(household.selectedAssets()).isEqualByComparingTo("500");
        assertThat(household.sources().householdNetWorth()).isEqualByComparingTo("500");
        assertThat(p.getAccountIds()).isEmpty();p.setScopeMode("CUSTOM");
        assertThat(service.load(1,p,today).selectedAssets()).isZero();
        cash.setType(AccountType.PROPERTY);p.getAccountIds().add(99L);p.getRealizableAmounts().put(99L,new BigDecimal("123"));
        assertThat(service.load(1,p,today).selectedAssets()).isEqualByComparingTo("500");
        when(row.endBalanceOrig()).thenReturn(new BigDecimal("600"));when(row.endBalanceBase()).thenReturn(new BigDecimal("600"));
        assertThat(service.load(1,p,today).selectedAssets()).isEqualByComparingTo("600");
    }
    @Test void netFundingIncludesAllActiveDebtsAndDoesNotTreatUnknownAmountsAsZero() {
        var p=setup();p.setVersion(2);p.setFundingScope("FAMILY_FINANCIAL_NET");
        var cash=Account.builder().id(91L).familyId(1L).displayName("现金").type(AccountType.CASH).currency("CNY").build();
        var loan=Account.builder().id(92L).familyId(1L).displayName("人民币贷款").type(AccountType.LOAN).currency("CNY").build();
        var foreign=Account.builder().id(93L).familyId(1L).displayName("外币贷款").type(AccountType.LOAN).currency("USD").build();
        var futures=Account.builder().id(95L).familyId(1L).displayName("期货账户").type(AccountType.FUTURES).currency("CNY").build();
        when(accounts.findActiveByFamily(1)).thenReturn(List.of(cash,loan,foreign,futures));
        var usd=balance(93L,"-100");
        when(usd.endBalanceBase()).thenReturn(new BigDecimal("-800"));
        when(usd.fxToBase()).thenReturn(new BigDecimal("8"));
        var rows=List.of(balance(91L,"5000"),balance(92L,"-200"),usd,balance(94L,"-9999"),balance(95L,"600"));
        for (var row : rows) when(row.periodStart()).thenReturn(today.withDayOfMonth(1));
        when(currentFacts.rows()).thenReturn(rows);
        var missing=service.load(1,p,today);
        assertThat(missing.debt()).isEqualByComparingTo("200");
        assertThat(missing.fundingComplete()).isFalse();
        assertThat(missing.problems()).anyMatch(note -> note.contains("外币贷款:缺少 USD 换汇来源"));

        when(rates.findRatesAsOf(1,today)).thenReturn(List.of(FxRate.builder().baseCurrency("CNY")
                .quoteCurrency("USD").rate(new BigDecimal("0.125")).periodStart(today.withDayOfMonth(1)).build()));
        var complete=service.load(1,p,today);
        assertThat(complete.selectedAssets()).isEqualByComparingTo("5600");
        assertThat(complete.sources().householdNetWorth()).isEqualByComparingTo("4600");
        assertThat(complete.sources().accountIds()).containsExactlyInAnyOrder(91L,95L);
        assertThat(complete.debt()).isEqualByComparingTo("1000");
        assertThat(complete.fundingComplete()).isTrue();
        when(usd.endBalanceOrig()).thenReturn(BigDecimal.ZERO);
        when(usd.endBalanceBase()).thenReturn(BigDecimal.ZERO);
        assertThat(service.load(1,p,today).fundingComplete()).isTrue();
    }

    @Test void missingActualSnapshotCannotBecomeACompleteReturnIntervalThroughCarryForward() {
        var p=setup();p.setVersion(2);p.setScopeMode("FAMILY_FINANCIAL");
        when(accounts.findActiveByFamily(1)).thenReturn(List.of(Account.builder().id(99L).familyId(1L)
                .displayName("历史现金").type(AccountType.CASH).currency("CNY").build()));
        var rows=new ArrayList<AccountPeriodFact>();var all=new ArrayList<Long>();var closed=new ArrayList<Long>();
        var points=new ArrayList<RetirementSourceMapper.SnapshotPoint>();
        for(int i=0;i<14;i++) {
            long id=i+1;all.add(id);var date=today.withDayOfMonth(1).minusMonths(13-i);
            BigDecimal zero=BigDecimal.ZERO,hundred=new BigDecimal("100");
            rows.add(new AccountPeriodFact(99L,"历史现金",AccountType.CASH,AccountClass.ASSET,AccountLiquidity.LIQUID,"CNY",1L,0,id,
                    date,date.withDayOfMonth(date.lengthOfMonth()),i==0?null:hundred,hundred,i==0?null:hundred,hundred,
                    zero,zero,zero,zero,zero,zero,zero,zero,i==0?null:zero,i==0?null:zero,BigDecimal.ONE));
            if(i<13){closed.add(id);points.add(new RetirementSourceMapper.SnapshotPoint(id,99L));}
        }
        var slice=new FactSlice(new FactFilter(1,PeriodType.MONTHLY,today.minusMonths(14),today,true,null,"CNY"),rows,all,14L,closed);
        when(facts.loadCurrentGoalFacts(1L,today,37,true)).thenReturn(slice);
        when(facts.cashflowBreakdown(any(),any())).thenReturn(new CashflowBreakdown(BigDecimal.ZERO,BigDecimal.ZERO,BigDecimal.ZERO));
        when(source.snapshots(eq(1L),any())).thenReturn(points);
        assertThat(service.load(1,p,today).sources().investment().percent()).isZero();
        points.remove(new RetirementSourceMapper.SnapshotPoint(12L,99L));
        var missing=service.load(1,p,today).sources().investment();
        assertThat(missing.percent()).isNull();assertThat(missing.problem()).contains("实际月末快照");
    }
}
