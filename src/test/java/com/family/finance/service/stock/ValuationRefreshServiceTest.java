package com.family.finance.service.stock;

import com.family.finance.domain.stock.Market;
import com.family.finance.service.broker.BrokerSyncService;
import com.family.finance.service.fund.FundNavService;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ValuationRefreshServiceTest {

    private final StockPriceScheduler markets = mock(StockPriceScheduler.class);
    private final FundNavService funds = mock(FundNavService.class);
    private final AccountValuationService valuation = mock(AccountValuationService.class);
    private final BrokerSyncService brokers = mock(BrokerSyncService.class);
    private final ValuationRefreshService service = new ValuationRefreshService(markets, funds, valuation, brokers);

    @Test
    void refreshesAllSourcesBeforeRecalculatingTheHousehold() {
        when(markets.refreshFuturesQuotes()).thenReturn(3);
        when(funds.refresh(1L, FundNavService.BUTTON_THROTTLE)).thenReturn(new FundNavService.Report(2, 1, List.of(), 0));
        when(brokers.syncEnabled(1L, 5L)).thenReturn(new BrokerSyncService.BatchSync(1, 1));
        when(valuation.refreshAllForFamily(1L, AccountValuationService.TriggerKind.MANUAL, 5L)).thenReturn(4);

        var report = service.refreshFamily(1L, 5L);

        var order = inOrder(brokers, markets, funds, valuation);
        order.verify(brokers).syncEnabled(1L, 5L);
        for (var market : ValuationRefreshService.MARKETS) order.verify(markets).fetchMarket(market);
        order.verify(markets).refreshFuturesQuotes();
        order.verify(funds).refresh(1L, FundNavService.BUTTON_THROTTLE);
        order.verify(valuation).refreshAllForFamily(1L, AccountValuationService.TriggerKind.MANUAL, 5L);
        assertThat(ValuationRefreshService.clean(report)).isTrue();
        assertThat(ValuationRefreshService.summary(report)).contains("期货行情已核对 3 个交易日", "券商同步 1/1", "已重算 4 个账户");
    }

    @Test
    void reportsPartialFailuresWhileStillRecalculatingAvailablePrices() {
        when(markets.fetchMarket(Market.HK)).thenThrow(new IllegalStateException("upstream unavailable"));
        when(funds.refresh(1L, FundNavService.BUTTON_THROTTLE)).thenReturn(new FundNavService.Report(1, 0, List.of("基金甲"), 0));
        when(brokers.syncEnabled(1L, 5L)).thenReturn(new BrokerSyncService.BatchSync(1, 2));
        when(valuation.refreshAllForFamily(1L, AccountValuationService.TriggerKind.MANUAL, 5L)).thenReturn(3);

        var report = service.refreshFamily(1L, 5L);

        assertThat(ValuationRefreshService.clean(report)).isFalse();
        assertThat(ValuationRefreshService.summary(report)).contains("本次未拉到期货行情", "券商同步 1/2", "已重算 3 个账户", "基金甲");
    }
}
