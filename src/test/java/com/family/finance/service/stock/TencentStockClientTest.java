package com.family.finance.service.stock;

import com.family.finance.domain.stock.Market;
import com.family.finance.domain.stock.StockPriceSnapshot;
import com.family.finance.repository.StockPriceSnapshotMapper;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.boot.test.web.client.MockServerRestTemplateCustomizer;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.http.MediaType;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

/**
 * TencentStockClient 解析单测 · v0.3 FR-52a 备源。
 */
class TencentStockClientTest {

    private final TencentStockClient client = new TencentStockClient(new RestTemplateBuilder());

    @Test
    void parsesAStockOneTicker() {
        // 腾讯格式:1~名称~code~当前价~...
        String body = "v_sh600519=\"1~贵州茅台~600519~1860.50~1830~1870~1845~12345~12345\";\n";
        Map<String, StockQuote> r = client.parseResponse(Market.CN, body);
        assertThat(r).hasSize(1);
        assertThat(r.get("600519").closePrice()).isEqualByComparingTo(new BigDecimal("1860.50"));
        assertThat(r.get("600519").currency()).isEqualTo("CNY");
        assertThat(r.get("600519").source()).isEqualTo("tencent");
    }

    @Test
    void parsesUsStockOneTicker() {
        String body = "v_usBABA=\"1~阿里巴巴~BABA~89.20~88.70~89.50~88.50\";\n";
        Map<String, StockQuote> r = client.parseResponse(Market.US, body);
        assertThat(r).hasSize(1);
        assertThat(r.get("BABA").closePrice()).isEqualByComparingTo(new BigDecimal("89.20"));
    }

    @Test
    void persistsDottedUsTickerFromTencentWhenSinaMissesIt() {
        var http = new MockServerRestTemplateCustomizer();
        var tencent = new TencentStockClient(new RestTemplateBuilder(http));
        http.getServer().expect(requestTo("https://qt.gtimg.cn/q=usBRK.B,usBABA"))
            .andRespond(withSuccess("""
                v_usBRK.B="1~Berkshire Hathaway B~BRK.B~500.25~499.50";
                v_usBABA="1~Alibaba~BABA~89.20~88.70";
                """, MediaType.TEXT_PLAIN));
        var tickers = List.of("BRK.B", "BABA");
        var sina = mock(SinaStockClient.class);
        when(sina.fetchBatch(Market.US, tickers)).thenReturn(Map.of(
            "BABA", new StockQuote("BABA", Market.US, new BigDecimal("89.15"), "USD", "sina")));
        var snapshots = mock(StockPriceSnapshotMapper.class);
        var fetcher = new StockPriceFetcher(sina, tencent, null, null, null, null, snapshots);
        var date = LocalDate.of(2026, 1, 2);

        assertThat(fetcher.fetchAndPersist(Market.US, tickers, date)).isEqualTo(2);

        http.getServer().verify();
        var captured = ArgumentCaptor.forClass(StockPriceSnapshot.class);
        verify(snapshots, times(2)).upsert(captured.capture());
        assertThat(captured.getAllValues()).satisfiesExactly(
            berkshire -> {
                assertThat(berkshire.getTicker()).isEqualTo("BRK.B");
                assertThat(berkshire.getMarket()).isEqualTo(Market.US);
                assertThat(berkshire.getCurrency()).isEqualTo("USD");
                assertThat(berkshire.getTradeDate()).isEqualTo(date);
                assertThat(berkshire.getClosePrice()).isEqualByComparingTo("500.25");
                assertThat(berkshire.getSource()).isEqualTo("tencent");
            },
            alibaba -> {
                assertThat(alibaba.getTicker()).isEqualTo("BABA");
                assertThat(alibaba.getClosePrice()).isEqualByComparingTo("89.15");
                assertThat(alibaba.getSource()).isEqualTo("sina");
            });
    }

    @Test
    void parsesHkStockOneTicker() {
        String body = "v_hk00700=\"1~腾讯控股~00700~401.20~395.00~402.00~398.50\";\n";
        Map<String, StockQuote> r = client.parseResponse(Market.HK, body);
        assertThat(r).hasSize(1);
        assertThat(r.get("00700").closePrice()).isEqualByComparingTo(new BigDecimal("401.20"));
    }

    @Test
    void emptyPayloadSkipped() {
        String body = "v_sh999999=\"\";\n";
        assertThat(client.parseResponse(Market.CN, body)).isEmpty();
    }

    @Test
    void shortPayloadSkipped() {
        String body = "v_sh600519=\"1~bad\";\n";
        assertThat(client.parseResponse(Market.CN, body)).isEmpty();
    }

    @Test
    void toTencentSymbolNormalizesPrefix() {
        assertThat(TencentStockClient.toTencentSymbol(Market.US, "baba")).isEqualTo("usBABA");
        assertThat(TencentStockClient.toTencentSymbol(Market.CN, "600519")).isEqualTo("sh600519");
        assertThat(TencentStockClient.toTencentSymbol(Market.HK, "00700")).isEqualTo("hk00700");
    }

    /** issue #3 回归:上交所 ETF / 科创板 / B 股都要落到 sh(旧 startsWith("6") 会漏)。 */
    @Test
    void toTencentSymbolCnEtfGoesToShanghai() {
        assertThat(TencentStockClient.toTencentSymbol(Market.CN, "513180")).isEqualTo("sh513180");
        assertThat(TencentStockClient.toTencentSymbol(Market.CN, "688981")).isEqualTo("sh688981");
        assertThat(TencentStockClient.toTencentSymbol(Market.CN, "900901")).isEqualTo("sh900901");
        assertThat(TencentStockClient.toTencentSymbol(Market.CN, "000001")).isEqualTo("sz000001");
        assertThat(TencentStockClient.toTencentSymbol(Market.CN, "300750")).isEqualTo("sz300750");
    }
}
