package com.family.finance.service.futures;

import static com.family.finance.service.futures.FuturesRoll.*;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.family.finance.domain.account.Account;
import com.family.finance.domain.account.AccountType;
import com.family.finance.domain.period.Period;
import com.family.finance.repository.AccountMapper;
import com.family.finance.repository.FuturesRollMapper;
import com.family.finance.repository.PeriodMapper;
import com.family.finance.repository.SnapshotMapper;
import com.family.finance.repository.TransferMapper;
import com.family.finance.service.EntryService;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;

class FuturesRollServiceTest {
    private static final long FAMILY = 1L;
    private static final long ACCOUNT = 7L;
    private static final String HISTORICAL = "IF1005";
    private static final LocalDate TRADE_DAY = LocalDate.of(2010, 5, 10);
    private static final LocalDate EQUITY_START = TRADE_DAY.plusDays(1);

    private final ObjectMapper json = new ObjectMapper().findAndRegisterModules();
    private final AccountMapper accounts = mock(AccountMapper.class);
    private final FuturesRollMapper books = mock(FuturesRollMapper.class);
    private final EntryService entry = mock(EntryService.class);
    private final PeriodMapper periods = mock(PeriodMapper.class);
    private final FuturesEquityService equity = mock(FuturesEquityService.class);
    private final FuturesRollMarket market = spy(new FuturesRollMarket(books, json));
    private final FuturesRollService service = new FuturesRollService(accounts, books, mock(TransferMapper.class),
            periods, mock(SnapshotMapper.class), entry, market, json, equity);

    @Test
    void threeFieldSetupWorksWithoutQuotesAndDoesNotCreateTrades() throws Exception {
        var saved = store(null);
        service.saveSetup(FAMILY, ACCOUNT, 0, Product.IC, Cycle.QUARTER, new BigDecimal("5300"));
        var first = service.view(FAMILY, ACCOUNT, Mode.SETTLEMENT);
        var configuration = first.book().setup();
        assertThat(first.book().started()).isTrue();
        assertThat(first.book().start()).isNull();
        assertThat(first.book().groups()).isEmpty();
        assertThat(first.setupView().profitPerLot()).isNull();
        assertThat(Product.IC.accepts(configuration.contract())).isTrue();

        var today = FuturesRollMarket.today();
        var quote = new Quote(configuration.contract(), null, new BigDecimal("5700"), null, 1L, 1L);
        doReturn(Map.of(today, new MarketDay(today, Map.of(configuration.contract(), quote), Map.of())))
                .when(market).load(today.minusDays(7), today);
        assertThat(service.view(FAMILY, ACCOUNT, Mode.SETTLEMENT).setupView().profitPerLot()).isEqualByComparingTo("80000");
        assertThat(saved.get().revision()).isEqualTo(1);
        verifyNoInteractions(entry, equity);
    }

    @Test
    void configurationUsesRecordedContractAndEditsKeepHistoricalBook() throws Exception {
        var book = settlementBook();
        var saved = store(book);
        service.saveSetup(FAMILY, ACCOUNT, 0, Product.IC, Cycle.MONTH, new BigDecimal("5000"));
        var first = json.readValue(saved.get().bookJson(), Book.class);
        assertThat(first.setup().contract()).isEqualTo("IC9912");
        assertThat(first.withSetup(null)).isEqualTo(book);
        assertThatThrownBy(() -> service.saveSetup(FAMILY, ACCOUNT, 0, Product.IC, Cycle.MONTH, BigDecimal.ONE))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> service.saveSetup(FAMILY, ACCOUNT, 1, Product.IC, Cycle.MONTH, BigDecimal.ZERO))
                .isInstanceOf(IllegalArgumentException.class);
        service.saveSetup(FAMILY, ACCOUNT, 1, Product.IC, Cycle.MONTH, new BigDecimal("5100"));
        var edited = json.readValue(saved.get().bookJson(), Book.class);
        assertThat(edited.setup()).isEqualTo(new Setup(Product.IC, Cycle.MONTH, new BigDecimal("5100"), "IC9912"));
        assertThat(edited.withSetup(null)).isEqualTo(book);
        verifyNoInteractions(entry, equity);
    }

    @Test
    void confirmingHoldingsDoesNotGuessAnEquityStartingPoint() throws Exception {
        var row = store(settlementBook().withCompleteCoverage(false).withBrokerDays(List.of()));
        service.preferences(FAMILY, ACCOUNT, 0, true, false, null);
        var view = service.view(FAMILY, ACCOUNT, Mode.SETTLEMENT);
        assertThat(view.book().completeCoverage()).isTrue();
        assertThat(view.valuationPending()).isTrue();
        assertThat(view.canAdopt()).isFalse();
        assertThat(row.get().revision()).isEqualTo(1);
        verifyNoInteractions(entry);
        verify(books, never()).saveProgress(anyLong(), any());
    }

    @Test
    void missingSettlementQuoteBlocksAdoptionWithoutOverwritingBalance() throws Exception {
        var book = settlementBook();
        store(book);
        var view = service.view(FAMILY, ACCOUNT, Mode.SETTLEMENT);
        assertThat(view.canAdopt()).isFalse();
        assertThat(view.adoptionProblem()).contains("缺结算价");
        assertThatThrownBy(() -> service.adopt(FAMILY, 3L, ACCOUNT, 0, book.start()))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining(view.adoptionProblem());
        verifyNoInteractions(entry);
        verify(equity, never()).apply(anyLong(), any(), any(), any(), any(), any());
        verify(books, never()).saveProgress(anyLong(), any());
    }

    @Test
    void adoptionCreatesCheckpointAndAppliesAlreadyAvailableLaterQuote() throws Exception {
        var book = settlementBook();
        var row = store(book);
        var broker = book.brokerDays().getFirst();
        var date = broker.date();
        var marketDay = new MarketDay(date, Map.of("IC9912",
                new Quote("IC9912", null, new BigDecimal("5000"), null, null, null)), Map.of());
        doReturn(Map.of(date, marketDay)).when(market).load(date, date);
        doReturn(Map.of(date, marketDay)).when(market).load(date, FuturesRollMarket.today());
        when(books.saveProgress(eq(FAMILY), any())).thenReturn(1);

        assertThat(service.view(FAMILY, ACCOUNT, Mode.SETTLEMENT).canAdopt()).isTrue();
        service.adopt(FAMILY, 3L, ACCOUNT, 0, date);

        verify(entry).submitBalance(eq(FAMILY), eq(3L), eq(11L), eq(ACCOUNT), eq(broker.equity()), anyList(), anyList(), anyString());
        var progress = org.mockito.ArgumentCaptor.forClass(FuturesRollMapper.EquityProgress.class);
        verify(books).saveProgress(eq(FAMILY), progress.capture());
        assertThat(progress.getValue().anchorNotional()).isEqualByComparingTo("1000000");
        assertThat(progress.getValue().appliedNet()).isZero();
        verify(equity).apply(eq(FAMILY), any(Period.class), any(Account.class), eq(book), eq(progress.getValue()), eq(3L));
        assertThat(json.readValue(row.get().bookJson(), Book.class).adoptedPeriods()).containsEntry(date, 11L);
    }

    private Book settlementBook() {
        LocalDate today = FuturesRollMarket.today();
        var period = Period.builder().id(11L).periodStart(today.minusDays(5)).periodEnd(today.plusDays(5)).build();
        when(periods.findBalancePeriod(FAMILY)).thenReturn(Optional.of(period));
        when(periods.lockBalancePeriod(FAMILY)).thenReturn(Optional.of(period));
        LocalDate date = today.minusDays(1);
        var opening = new Trade("opening", Kind.OPEN, "IC9912", date, 1,
                new BigDecimal("4900"), BigDecimal.ZERO, null, null);
        return Book.empty().withStart(date).withCompleteCoverage(true)
                .withGroups(List.of(new Group("group", Product.IC, Cycle.MONTH, List.of(opening), null)))
                .withBrokerDays(List.of(new BrokerDay(date, new BigDecimal("123456"), null, null, null, true, null)));
    }

    @Test
    void firstHoldingCanUseHistoricalContractWithoutCachedQuotes() throws Exception {
        var saved = store(null);

        assertThatThrownBy(() -> service.open(FAMILY, ACCOUNT, 0, Product.IF, Cycle.MONTH,
                trade(Kind.BASELINE, TRADE_DAY, "3000"))).isInstanceOf(IllegalArgumentException.class);
        service.open(FAMILY, ACCOUNT, 0, Product.IF, Cycle.MONTH, trade(Kind.OPEN, TRADE_DAY, "3000"));

        var book = json.readValue(saved.get().bookJson(), Book.class);
        assertThat(book.start()).isEqualTo(TRADE_DAY);
        assertThat(book.groups().getFirst().trades()).singleElement().satisfies(t -> {
            assertThat(t.kind()).isEqualTo(Kind.OPEN);
            assertThat(t.contract()).isEqualTo(HISTORICAL);
        });
        assertThatThrownBy(() -> service.open(FAMILY, ACCOUNT, 0, Product.IF, Cycle.MONTH,
                trade(Kind.OPEN, LocalDate.of(2010, 4, 15), "3000"))).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> service.open(FAMILY, ACCOUNT, 0, Product.IF, Cycle.MONTH,
                trade(Kind.OPEN, FuturesRollMarket.today().plusDays(1), "3000"))).isInstanceOf(IllegalArgumentException.class);
        verifyNoInteractions(entry);
    }

    @Test
    void historicalOpeningAndCorrectionExtendStrategyHistoryButKeepLegacyEquityAnchor() throws Exception {
        var original = Book.empty().withStart(EQUITY_START).withOpeningEquity(new BigDecimal("500000"));
        var saved = store(original);
        LocalDate today = FuturesRollMarket.today();
        doReturn(Map.of(TRADE_DAY, marketDay(TRADE_DAY, "3010"), EQUITY_START, marketDay(EQUITY_START, "3020")))
                .when(market).load(TRADE_DAY, today);

        service.open(FAMILY, ACCOUNT, 0, Product.IF, Cycle.MONTH, trade(Kind.OPEN, TRADE_DAY, "3000"));
        var recorded = service.view(FAMILY, ACCOUNT, Mode.SETTLEMENT);
        assertThat(recorded.all().knownNet()).isEqualByComparingTo("6000");
        assertThat(recorded.estimate()).isEqualByComparingTo("503000");

        var group = recorded.book().groups().getFirst();
        service.trade(FAMILY, ACCOUNT, 1, group.id(), trade(Kind.OPEN, TRADE_DAY, "2995"), group.trades().getFirst().id());
        var corrected = service.view(FAMILY, ACCOUNT, Mode.SETTLEMENT);
        assertThat(corrected.all().knownNet()).isEqualByComparingTo("7500");
        assertThat(corrected.estimate()).isEqualByComparingTo("503000");
        assertThat(corrected.book().start()).isEqualTo(EQUITY_START);
        assertThat(corrected.book().openingEquity()).isEqualByComparingTo("500000");

        assertThatThrownBy(() -> service.trade(FAMILY, ACCOUNT, 2, group.id(), trade(Kind.CLOSE, TRADE_DAY.minusDays(1), "3000"), null))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining(HISTORICAL);
        assertThat(saved.get().revision()).isEqualTo(2);
        verifyNoInteractions(entry);
    }

    private AtomicReference<FuturesRollMapper.BookRow> store(Book initial) throws Exception {
        var account = new Account();
        account.setId(ACCOUNT);
        account.setType(AccountType.FUTURES);
        account.setCurrency("CNY");
        when(accounts.findById(FAMILY, ACCOUNT)).thenReturn(Optional.of(account));
        when(books.lockAccount(FAMILY, ACCOUNT)).thenReturn(Optional.of(ACCOUNT));
        var row = new AtomicReference<>(initial == null ? null
                : new FuturesRollMapper.BookRow(ACCOUNT, 0, json.writeValueAsString(initial)));
        when(books.find(FAMILY, ACCOUNT)).thenAnswer(call -> Optional.ofNullable(row.get()));
        when(books.insert(eq(FAMILY), eq(ACCOUNT), anyString())).thenAnswer(call -> {
            row.set(new FuturesRollMapper.BookRow(ACCOUNT, 1, call.getArgument(2)));
            return 1;
        });
        when(books.update(eq(FAMILY), eq(ACCOUNT), anyLong(), anyString())).thenAnswer(call -> {
            row.set(new FuturesRollMapper.BookRow(ACCOUNT, row.get().revision() + 1, call.getArgument(3)));
            return 1;
        });
        return row;
    }

    private static Trade trade(Kind kind, LocalDate date, String price) {
        return new Trade("synthetic", kind, HISTORICAL, date, 1, new BigDecimal(price), BigDecimal.ZERO, null, null);
    }

    private static MarketDay marketDay(LocalDate date, String settlement) {
        var quote = new Quote(HISTORICAL, null, new BigDecimal(settlement), null, 100L, 100L);
        return new MarketDay(date, Map.of(HISTORICAL, quote), Map.of());
    }
}
