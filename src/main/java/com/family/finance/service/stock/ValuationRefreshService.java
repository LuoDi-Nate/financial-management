package com.family.finance.service.stock;

import com.family.finance.domain.stock.Market;
import com.family.finance.service.broker.BrokerSyncService;
import com.family.finance.service.fund.FundNavService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

/** 仪表盘、填报页和持仓页共用的家庭资产刷新。 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ValuationRefreshService {

    /** 市场清单的单一来源 */
    public static final List<Market> MARKETS = List.of(Market.US, Market.CN, Market.HK, Market.CRYPTO, Market.METAL);

    private final StockPriceScheduler scheduler;
    private final FundNavService fundNavService;
    private final AccountValuationService valuationService;
    private final BrokerSyncService brokerSyncService;

    public record RefreshReport(int marketsOk, int marketsTotal, int futuresQuoteDays, FundNavService.Report funds,
                                BrokerSyncService.BatchSync brokers, Integer accountsRefreshed) {
        public boolean allMarketsOk() { return marketsOk == marketsTotal; }
    }

    public RefreshReport refreshFamily(long familyId, Long memberId) {
        BrokerSyncService.BatchSync brokers = null;
        try {
            brokers = brokerSyncService.syncEnabled(familyId, memberId);
        } catch (Exception e) {
            log.warn("refresh · broker batch failed", e);
        }
        int ok = 0;
        for (Market mk : MARKETS) {
            try {
                scheduler.fetchMarket(mk);
                ok++;
            } catch (Exception e) {
                log.warn("refresh · fetchMarket failed · market={}: {}", mk, e.toString());
            }
        }
        int futuresQuoteDays = scheduler.refreshFuturesQuotes();
        int futuresAccounts = scheduler.refreshFuturesBalances(familyId, memberId);
        FundNavService.Report funds;
        try {
            funds = fundNavService.refresh(familyId, FundNavService.BUTTON_THROTTLE);
        } catch (Exception e) {
            log.warn("refresh · 基金净值同步失败: {}", e.toString());
            funds = new FundNavService.Report(0, 0, List.of("基金净值同步出错"), 0);
        }
        Integer accounts = null;
        try {
            accounts = futuresAccounts + valuationService.refreshAllForFamily(familyId, AccountValuationService.TriggerKind.MANUAL, memberId);
        } catch (Exception e) {
            log.warn("refresh · valuation refresh failed: {}", e.toString());
        }
        return new RefreshReport(ok, MARKETS.size(), futuresQuoteDays, funds, brokers, accounts);
    }

    /** 给 toast / 持仓页提示用的一句话(FR-963:点名没拉到的基金) */
    public static String summary(RefreshReport r) {
        StringBuilder sb = new StringBuilder();
        if (r.allMarketsOk()) sb.append(r.marketsTotal()).append(" 市场估值已刷新");
        else if (r.marketsOk() > 0) sb.append("仅 ").append(r.marketsOk()).append("/").append(r.marketsTotal()).append(" 市场估值刷新成功");
        else sb.append(r.marketsTotal()).append(" 市场估值均刷新失败 · 上游限流/网络");
        if (r.futuresQuoteDays() > 0) sb.append(" · 期货行情已核对 ").append(r.futuresQuoteDays()).append(" 个交易日");
        else sb.append(" · 本次未拉到期货行情");
        if (r.funds() != null && r.funds().any()) {
            sb.append(" · ").append(r.funds().navRows()).append(" 只基金");
            if (r.funds().mmfAccrued() > 0) sb.append("(货币基金结转 ").append(r.funds().mmfAccrued()).append(" 只)");
        }
        if (r.brokers() == null) sb.append(" · 券商同步失败");
        else if (r.brokers().attempted() > 0) {
            sb.append(" · 券商同步 ").append(r.brokers().succeeded()).append("/").append(r.brokers().attempted()).append(" 个账户");
        }
        if (r.accountsRefreshed() == null) sb.append(" · 账户估值写入失败");
        else sb.append(" · 已重算 ").append(r.accountsRefreshed()).append(" 个账户");
        if (r.funds() != null && !r.funds().failed().isEmpty()) {
            sb.append(" · 没拉到:").append(String.join(";", r.funds().failed()));
        }
        return sb.toString();
    }

    public static boolean clean(RefreshReport r) {
        return r.allMarketsOk() && r.futuresQuoteDays() > 0 && r.accountsRefreshed() != null
                && r.funds().failed().isEmpty() && r.brokers() != null
                && r.brokers().succeeded() == r.brokers().attempted();
    }
}
