package com.family.finance.service.futures;

import static com.family.finance.service.futures.FuturesRoll.*;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.family.finance.repository.FuturesRollMapper;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.math.BigDecimal;
import java.net.HttpURLConnection;
import java.net.URI;
import java.nio.charset.Charset;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

@Service
public class FuturesRollMarket {
    private static final ZoneId CHINA = ZoneId.of("Asia/Shanghai");
    private static final DateTimeFormatter YMD = DateTimeFormatter.BASIC_ISO_DATE;
    private static final DateTimeFormatter YM = DateTimeFormatter.ofPattern("yyyyMM");
    private static final Charset EXCHANGE_ENCODING = Charset.forName("GB18030");
    private static final int MAX_RESPONSE = 512 * 1024;

    private final FuturesRollMapper mapper;
    private final ObjectMapper json;
    private LocalDate lastContractRefresh;
    private long lastContractRefreshAt;

    public FuturesRollMarket(FuturesRollMapper mapper, ObjectMapper json) {
        this.mapper = mapper;
        this.json = json;
    }

    public static LocalDate today() { return LocalDate.now(CHINA); }

    public Map<LocalDate, MarketDay> load(LocalDate from, LocalDate to) {
        var days = new TreeMap<LocalDate, MarketDay>();
        for (var entry : mapper.marketRange(from, to)) {
            days.put(entry.tradeDate(), read(entry.marketJson(), MarketDay.class));
        }
        return days;
    }

    public int refreshRecent() {
        LocalDate today = today();
        return refresh(today.minusDays(5), today);
    }

    public record ContractChoice(String code, String label, BigDecimal settlement) {}
    public record ContractChoices(LocalDate quoteDate, List<ContractChoice> contracts) {}

    public ContractChoices contracts(Product product, LocalDate date) {
        checkContractDate(product, date);
        if (date.isBefore(product.firstTrade)) return new ContractChoices(null, List.of());
        return choices(product, date, load(date.minusDays(7), date));
    }

    private static void checkContractDate(Product product, LocalDate date) {
        if (product == null || date == null || date.isAfter(today())) {
            throw new IllegalArgumentException("请选择标的和有效的交易日期");
        }
    }

    public synchronized ContractChoices refreshContracts(Product product, LocalDate date) {
        checkContractDate(product, date);
        if (date.isBefore(product.firstTrade)) return new ContractChoices(null, List.of());
        var history = load(date.minusDays(7), date);
        long now = System.nanoTime();
        if (lastContractRefreshAt == 0 || now - lastContractRefreshAt >= java.time.Duration.ofSeconds(15).toNanos()) {
            lastContractRefreshAt = now;
            lastContractRefresh = date;
            int attempts = 0;
            for (LocalDate day = date; attempts < 3 && !Thread.currentThread().isInterrupted(); day = day.minusDays(1)) {
                if (day.getDayOfWeek() == DayOfWeek.SATURDAY || day.getDayOfWeek() == DayOfWeek.SUNDAY) continue;
                attempts++;
                var latest = exchangeDay(day);
                if (latest.isEmpty()) continue;
                var refreshed = mergeDay(day, history.get(day), latest, Map.of());
                if (!refreshed.equals(history.put(day, refreshed))) mapper.upsertMarket(day, write(refreshed));
                break;
            }
        } else if (!date.equals(lastContractRefresh)) {
            throw new IllegalArgumentException("行情刚补拉过，请稍后重试");
        }
        return choices(product, date, history);
    }

    static ContractChoices choices(Product product, LocalDate date, Map<LocalDate, MarketDay> history) {
        Comparator<Quote> activity = Comparator.comparing(Quote::volume, Comparator.nullsLast(Comparator.reverseOrder()))
                .thenComparing(Quote::openInterest, Comparator.nullsLast(Comparator.reverseOrder()))
                .thenComparing(Quote::contract);
        return history.values().stream().filter(day -> !day.date().isAfter(date))
                .sorted(Comparator.comparing(MarketDay::date).reversed()).map(day -> {
                    var quotes = day.contracts().values().stream().filter(q -> product.accepts(q.contract()))
                            .filter(q -> {
                                var expiry = FuturesRollCalculator.expiryReference(q.contract());
                                return expiry.isAfter(date) || expiry.equals(date) && day.date().equals(date)
                                        && q.volume() != null && q.volume() > 0;
                            }).sorted(activity).toList();
                    var options = new java.util.ArrayList<ContractChoice>();
                    for (int i = 0; i < quotes.size(); i++) {
                        Quote quote = quotes.get(i);
                        String tag = quote.volume() == null || quote.volume() == 0 ? ""
                                : i == 0 ? " · 主力" : i == 1 ? " · 次主力" : "";
                        boolean sameDay = day.date().equals(date);
                        options.add(new ContractChoice(quote.contract(), quote.contract() + tag,
                                sameDay ? quote.settlement() : null));
                    }
                    return new ContractChoices(day.date(), List.copyOf(options));
                }).filter(c -> !c.contracts().isEmpty()).findFirst().orElseGet(() -> listedMonths(product, date));
    }

    private static ContractChoices listedMonths(Product product, LocalDate date) {
        if (date.isBefore(product.firstTrade)) return new ContractChoices(null, List.of());
        YearMonth month = YearMonth.from(date);
        if (FuturesRollCalculator.expiryReference(contractCode(product, month)).isBefore(date)) month = month.plusMonths(1);
        YearMonth next = month.plusMonths(1);
        YearMonth quarter = next.plusMonths(3 - next.getMonthValue() % 3);
        return new ContractChoices(null, List.of(month, next, quarter, quarter.plusMonths(3)).stream()
                .map(m -> contractCode(product, m)).map(code -> new ContractChoice(code, code, null)).toList());
    }

    private static String contractCode(Product product, YearMonth month) {
        return String.format(Locale.ROOT, "%s%02d%02d", product.name(), month.getYear() % 100, month.getMonthValue());
    }

    public synchronized int refresh(LocalDate from, LocalDate to) {
        if (from == null || to == null || from.isAfter(to) || from.plusDays(31).isBefore(to) || to.isAfter(today())) {
            throw new IllegalArgumentException("每次可补拉最近一段不超过 32 天的历史行情");
        }
        Map<LocalDate, MarketDay> stored = load(from, to);
        Map<Product, Map<LocalDate, BigDecimal>> indices = new EnumMap<>(Product.class);
        for (Product product : Product.values()) indices.put(product, indexCloses(product, from, to));

        int updated = 0;
        for (LocalDate date = from; !date.isAfter(to); date = date.plusDays(1)) {
            if (Thread.currentThread().isInterrupted()) break;
            if (date.getDayOfWeek() == DayOfWeek.SATURDAY || date.getDayOfWeek() == DayOfWeek.SUNDAY) continue;
            MarketDay existing = stored.get(date);
            Map<String, Quote> latest = exchangeDay(date);
            if (latest.isEmpty() && existing == null) continue;
            var index = new EnumMap<Product, BigDecimal>(Product.class);
            for (Product product : Product.values()) {
                BigDecimal close = indices.get(product).get(date);
                if (close != null) index.put(product, close);
            }
            MarketDay refreshed = mergeDay(date, existing, latest, index);
            if (!refreshed.equals(existing)) mapper.upsertMarket(date, write(refreshed));
            if (!latest.isEmpty()) updated++;
        }
        return updated;
    }

    private static MarketDay mergeDay(LocalDate date, MarketDay existing, Map<String, Quote> latest,
                                      Map<Product, BigDecimal> latestIndices) {
        var quotes = new TreeMap<String, Quote>();
        var indices = new EnumMap<Product, BigDecimal>(Product.class);
        if (existing != null) {
            quotes.putAll(existing.contracts());
            indices.putAll(existing.indices());
        }
        latest.forEach((code, quote) -> quotes.merge(code, quote, FuturesRollMarket::mergeQuote));
        indices.putAll(latestIndices);
        return new MarketDay(date, quotes, indices);
    }

    private Map<String, Quote> exchangeDay(LocalDate date) {
        String path = date.format(YM) + "/" + String.format(java.util.Locale.ROOT, "%02d", date.getDayOfMonth())
                + "/" + date.format(YMD) + "_1.csv";
        byte[] body = fetch("http://www.cffex.com.cn/sj/hqsj/rtj/" + path);
        return body == null ? Map.of() : parseExchange(new String(body, EXCHANGE_ENCODING));
    }

    static Map<String, Quote> parseExchange(String csv) {
        var rows = csv.lines().iterator();
        if (!rows.hasNext()) return Map.of();
        var header = Arrays.asList(rows.next().replace("\uFEFF", "").strip().split(",", -1));
        int contract = header.indexOf("合约代码"), close = header.indexOf("今收盘"), settlement = header.indexOf("今结算");
        int previous = header.indexOf("前结算"), volume = header.indexOf("成交量"), openInterest = header.indexOf("持仓量");
        if (Math.min(Math.min(contract, close), Math.min(previous, settlement)) < 0 || volume < 0 || openInterest < 0) return Map.of();
        Map<String, Quote> quotes = new HashMap<>();
        while (rows.hasNext()) {
            String[] cells = rows.next().split(",", -1);
            if (cells.length < header.size()) continue;
            String code = cells[contract].strip();
            if (Arrays.stream(Product.values()).noneMatch(product -> product.accepts(code))) continue;
            BigDecimal closePrice = positive(cells[close]), settlePrice = positive(cells[settlement]);
            if (closePrice == null && settlePrice == null) continue;
            Quote quote = new Quote(code, closePrice, settlePrice, positive(cells[previous]), count(cells[volume]), count(cells[openInterest]));
            if (quotes.putIfAbsent(code, quote) != null) return Map.of();
        }
        return quotes;
    }

    private static Quote mergeQuote(Quote old, Quote latest) {
        return new Quote(latest.contract(), latest.close() == null ? old.close() : latest.close(),
                latest.settlement() == null ? old.settlement() : latest.settlement(),
                latest.previousSettlement() == null ? old.previousSettlement() : latest.previousSettlement(),
                latest.volume() == null ? old.volume() : latest.volume(),
                latest.openInterest() == null ? old.openInterest() : latest.openInterest());
    }

    private Map<LocalDate, BigDecimal> indexCloses(Product product, LocalDate from, LocalDate to) {
        String symbol = "sh" + product.indexCode;
        byte[] primary = fetch("https://web.ifzq.gtimg.cn/appstock/app/fqkline/get?param=" + symbol
                + ",day," + from + "," + to + ",32,qfq");
        if (primary != null) {
            Map<LocalDate, BigDecimal> values = parseTencent(json, primary, symbol, from, to);
            if (!values.isEmpty()) return values;
        }
        byte[] body = fetch("https://push2his.eastmoney.com/api/qt/stock/kline/get?secid=1." + product.indexCode
                + "&fields1=f1&fields2=f51,f52,f53&klt=101&fqt=0&beg=" + from.format(YMD) + "&end=" + to.format(YMD));
        if (body == null) return Map.of();
        try {
            var response = json.readTree(body);
            var data = response.path("data");
            if (response.path("rc").asInt(-1) != 0 || !product.indexCode.equals(data.path("code").asText())
                    || !data.path("klines").isArray()) return Map.of();
            var values = new HashMap<LocalDate, BigDecimal>();
            for (var node : data.path("klines")) {
                String[] parts = node.asText().split(",", -1);
                if (parts.length != 3) continue;
                LocalDate day = LocalDate.parse(parts[0]);
                BigDecimal price = positive(parts[2]);
                if (price != null && !day.isBefore(from) && !day.isAfter(to)) values.put(day, price);
            }
            return values;
        } catch (IOException | RuntimeException ex) {
            return Map.of();
        }
    }

    static Map<LocalDate, BigDecimal> parseTencent(ObjectMapper json, byte[] body, String symbol,
                                                    LocalDate from, LocalDate to) {
        try {
            JsonNode response = json.readTree(body);
            JsonNode rows = response.path("data").path(symbol).path("day");
            if (response.path("code").asInt(-1) != 0 || !rows.isArray()) return Map.of();
            var values = new HashMap<LocalDate, BigDecimal>();
            for (JsonNode row : rows) {
                if (!row.isArray() || row.size() < 3) continue;
                LocalDate day = LocalDate.parse(row.path(0).asText());
                BigDecimal price = positive(row.path(2).asText());
                if (price != null && !day.isBefore(from) && !day.isAfter(to)) values.put(day, price);
            }
            return values;
        } catch (IOException | RuntimeException ex) {
            return Map.of();
        }
    }

    private byte[] fetch(String uri) {
        HttpURLConnection connection = null;
        try {
            connection = (HttpURLConnection) URI.create(uri).toURL().openConnection();
            connection.setConnectTimeout(3000);
            connection.setReadTimeout(4000);
            connection.setInstanceFollowRedirects(false);
            if (connection.getResponseCode() != HttpURLConnection.HTTP_OK
                    || connection.getContentLengthLong() > MAX_RESPONSE) return null;
            try (var stream = connection.getInputStream()) {
                byte[] body = stream.readNBytes(MAX_RESPONSE + 1);
                return body.length <= MAX_RESPONSE ? body : null;
            }
        } catch (IOException ex) {
            return null;
        } finally {
            if (connection != null) connection.disconnect();
        }
    }

    private static BigDecimal positive(String value) {
        try {
            BigDecimal parsed = new BigDecimal(value.strip());
            return parsed.signum() > 0 && parsed.precision() <= 18 && parsed.scale() >= 0 && parsed.scale() <= 8 ? parsed : null;
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private static Long count(String value) {
        try {
            long parsed = Long.parseLong(value.strip());
            return parsed < 0 ? null : parsed;
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    <T> T read(String value, Class<T> type) {
        try { return json.readValue(value, type); }
        catch (JsonProcessingException ex) { throw new IllegalStateException("期货账本数据无法读取", ex); }
    }

    String write(Object value) {
        try { return json.writeValueAsString(value); }
        catch (JsonProcessingException ex) { throw new IllegalStateException("期货账本数据无法保存", ex); }
    }
}
