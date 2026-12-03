package com.family.finance.service.futures;

import static com.family.finance.service.futures.FuturesRoll.*;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.family.finance.domain.account.Account;
import com.family.finance.domain.account.AccountType;
import com.family.finance.repository.AccountMapper;
import com.family.finance.repository.FuturesRollMapper;
import com.family.finance.repository.PeriodMapper;
import com.family.finance.repository.SnapshotMapper;
import com.family.finance.repository.TransferMapper;
import com.family.finance.service.EntryService;
import java.math.BigDecimal;
import java.time.LocalDate;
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
    private final FuturesRollMarket market = spy(new FuturesRollMarket(books, json));
    private final FuturesRollService service = new FuturesRollService(accounts, books, mock(TransferMapper.class),
            mock(PeriodMapper.class), mock(SnapshotMapper.class), entry, market, json, mock(FuturesEquityService.class));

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
