package com.family.finance.service.futures;

import static com.family.finance.service.futures.FuturesRoll.*;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.family.finance.domain.account.Account;
import com.family.finance.domain.account.AccountType;
import com.family.finance.domain.period.Period;
import com.family.finance.domain.snapshot.PeriodSnapshot;
import com.family.finance.domain.transfer.Transfer;
import com.family.finance.repository.*;
import com.family.finance.service.EntryService;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;

class FuturesEquityServiceTest {
    private static final long FAMILY = 1L;
    private static final long ACCOUNT = 7L;
    private static final long MEMBER = 3L;
    private static final String CONTRACT = "IC9912";
    private final LocalDate today = FuturesRollMarket.today();
    private final LocalDate fillDay = today.minusDays(20);
    private final Account account = Account.builder().id(ACCOUNT).currency("CNY").type(AccountType.FUTURES)
            .primaryOwnerMemberId(MEMBER).build();
    private final Period period = Period.builder().id(9L).periodStart(today.minusDays(2)).periodEnd(today.plusDays(5)).build();
    private final Book book = Book.empty().withStart(fillDay).withCompleteCoverage(true).withGroups(List.of(
            new Group("group", Product.IC, Cycle.MONTH, List.of(new Trade("fill", Kind.OPEN, CONTRACT, fillDay, 1,
                    amount("5430"), BigDecimal.ZERO, null, null)), null)));
    private final ObjectMapper json = new ObjectMapper().findAndRegisterModules();
    private final AccountMapper accounts = mock(AccountMapper.class);
    private final FuturesRollMapper books = mock(FuturesRollMapper.class);
    private final PeriodMapper periods = mock(PeriodMapper.class);
    private final FuturesRollMarket market = mock(FuturesRollMarket.class);
    private final EntryService entry = mock(EntryService.class);
    private final SnapshotMapper snapshots = mock(SnapshotMapper.class);
    private final TransferMapper transfers = mock(TransferMapper.class);
    private final StockValuationEventMapper valuations = mock(StockValuationEventMapper.class);
    private final FuturesEquityService equity = new FuturesEquityService(accounts, books, periods, market, entry, json,
            mock(MemberMapper.class), snapshots, transfers, valuations);
    private final AtomicReference<FuturesRollMapper.EquityProgress> progress = new AtomicReference<>();
    private final AtomicReference<BigDecimal> balance = new AtomicReference<>(amount("700000"));

    FuturesEquityServiceTest() {
        when(books.progress(FAMILY, ACCOUNT)).thenAnswer(call -> Optional.ofNullable(progress.get()));
        when(books.saveProgress(eq(FAMILY), any())).thenAnswer(call -> {
            progress.set(call.getArgument(1));
            return 1;
        });
        when(snapshots.findByPeriodAndAccount(FAMILY, period.getId(), ACCOUNT)).thenAnswer(call -> Optional.of(
                PeriodSnapshot.builder().endBalance(balance.get()).build()));
        doAnswer(call -> {
            balance.updateAndGet(current -> current.add(call.getArgument(3)));
            return null;
        }).when(entry).applyFuturesValuation(eq(period), eq(account), eq(MEMBER), any(), anyString());
    }

    @Test
    void backdatedOpeningUsesLatestCompleteQuoteAndOnlyBooksEachDeltaOnce() {
        fund();
        LocalDate lastComplete = today.minusDays(1);
        when(market.load(fillDay, today)).thenReturn(Map.of(lastComplete, quote(lastComplete, "5852"),
                today, new MarketDay(today, Map.of(), Map.of())));

        assertThat(equity.update(FAMILY, period, account, book, MEMBER)).isTrue();
        assertThat(balance.get()).isEqualByComparingTo("784400");
        assertThat(progress.get().anchorDate()).isEqualTo(fillDay);
        assertThat(progress.get().valuationDate()).isEqualTo(lastComplete);
        assertThat(equity.update(FAMILY, period, account, book, MEMBER)).isTrue();
        assertThat(balance.get()).isEqualByComparingTo("784400");

        when(market.load(fillDay, today)).thenReturn(Map.of(today, quote(today, "5838")));
        assertThat(equity.update(FAMILY, period, account, book, MEMBER)).isTrue();
        assertThat(balance.get()).isEqualByComparingTo("781600");
        verify(entry, times(2)).applyFuturesValuation(eq(period), eq(account), eq(MEMBER), any(), anyString());
    }

    @Test
    void refreshStartsAnExistingFundedBookAndWaitsForTheFirstQuote() throws Exception {
        fund();
        when(periods.lockBalancePeriod(FAMILY)).thenReturn(Optional.of(period));
        when(books.lockAccount(FAMILY, ACCOUNT)).thenReturn(Optional.of(ACCOUNT));
        when(accounts.findById(FAMILY, ACCOUNT)).thenReturn(Optional.of(account));
        when(books.find(FAMILY, ACCOUNT)).thenReturn(Optional.of(
                new FuturesRollMapper.BookRow(ACCOUNT, 1, json.writeValueAsString(book))));

        equity.refresh(FAMILY, ACCOUNT, MEMBER);
        assertThat(balance.get()).isEqualByComparingTo("700000");
        verifyNoInteractions(entry);
        assertThat(progress.get()).isNotNull();

        when(market.load(fillDay, today)).thenReturn(Map.of(today, quote(today, "5852")));
        assertThat(equity.refresh(FAMILY, ACCOUNT, MEMBER)).isTrue();
        assertThat(balance.get()).isEqualByComparingTo("784400");
        verify(entry).applyFuturesValuation(eq(period), eq(account), eq(MEMBER), eq(amount("84400.00")), anyString());
    }

    @Test
    void unmatchedBalanceRequiresExplicitCurrentConfirmation() {
        when(market.load(fillDay, today)).thenReturn(Map.of(today, quote(today, "5852")));
        assertThat(equity.update(FAMILY, period, account, book, MEMBER)).isFalse();
        assertThatThrownBy(() -> equity.confirmOpeningBalance(FAMILY, period, account, book, MEMBER, amount("699999")))
                .isInstanceOf(IllegalArgumentException.class);
        verifyNoInteractions(entry);

        equity.confirmOpeningBalance(FAMILY, period, account, book, MEMBER, amount("700000"));
        assertThat(balance.get()).isEqualByComparingTo("784400");
        assertThatThrownBy(() -> equity.confirmOpeningBalance(FAMILY, period, account, book, MEMBER, amount("784400")))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void priorSettlementOrValuationDoesNotRestartFromTradeCosts() {
        fund();
        assertThat(equity.update(FAMILY, period, account, book.withAdoptedPeriods(Map.of(today, 9L)), MEMBER)).isFalse();
        assertThat(equity.update(FAMILY, period, account, book.withOpeningEquity(balance.get()), MEMBER)).isFalse();
        assertThat(equity.update(FAMILY, period, account, book.withCompleteCoverage(false), MEMBER)).isFalse();
        when(valuations.findRecentByAccount(FAMILY, ACCOUNT, 1)).thenReturn(List.of(
                mock(com.family.finance.domain.stock.StockValuationEvent.class)));
        assertThat(equity.update(FAMILY, period, account, book, MEMBER)).isFalse();
        verify(books, never()).saveProgress(anyLong(), any());
        verifyNoInteractions(entry);
    }

    private void fund() {
        when(transfers.findCommittedForAccount(FAMILY, ACCOUNT)).thenReturn(List.of(
                Transfer.builder().fromAccountId(2L).toAccountId(ACCOUNT).amount(amount("700000")).build()));
    }

    private static MarketDay quote(LocalDate date, String price) {
        return new MarketDay(date, Map.of(CONTRACT, new Quote(CONTRACT, null, amount(price), null, null, null)), Map.of());
    }

    private static BigDecimal amount(String value) {
        return new BigDecimal(value);
    }
}
