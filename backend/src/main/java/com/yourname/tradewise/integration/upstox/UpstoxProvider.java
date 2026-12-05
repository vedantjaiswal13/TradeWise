// Upstox REST client implementing MarketDataProvider with rate limiting and exponential backoff; called by StockService and MarketHoursService.
package com.yourname.tradewise.integration.upstox;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.yourname.tradewise.cache.PriceCache.CachedQuote;
import com.yourname.tradewise.config.UpstoxProperties;
import com.yourname.tradewise.integration.MarketDataProvider;
import com.yourname.tradewise.integration.yahoo.YahooFinanceProvider;
import com.yourname.tradewise.model.dto.response.CandleResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.atomic.AtomicLong;

@Component
public class UpstoxProvider implements MarketDataProvider {

    private static final Logger log = LoggerFactory.getLogger(UpstoxProvider.class);
    private static final ZoneId IST = ZoneId.of("Asia/Kolkata");

    private final UpstoxProperties properties;
    private final ObjectMapper objectMapper;
    private final YahooFinanceProvider yahooFallback;
    private final HttpClient httpClient;
    private final AtomicLong lastRequestTimeMs = new AtomicLong(0);

    public UpstoxProvider(
            UpstoxProperties properties,
            ObjectMapper objectMapper,
            YahooFinanceProvider yahooFallback
    ) {
        this.properties = properties;
        this.objectMapper = objectMapper;
        this.yahooFallback = yahooFallback;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .build();
    }

    @Override
    public Optional<CachedQuote> fetchLtpQuote(String symbol, String instrumentKey) {
        if (!hasToken()) {
            return yahooFallback.fetchLtpQuote(symbol, instrumentKey);
        }
        String encodedKey = URLEncoder.encode(instrumentKey, StandardCharsets.UTF_8);
        String url = properties.baseUrl() + "/v3/market-quote/ltp?instrument_key=" + encodedKey;
        Optional<JsonNode> rootOpt = getJsonWithRetry(url);
        if (rootOpt.isEmpty()) {
            return yahooFallback.fetchLtpQuote(symbol, instrumentKey);
        }
        JsonNode data = rootOpt.get().path("data");
        Iterator<JsonNode> elements = data.elements();
        if (!elements.hasNext()) {
            return Optional.empty();
        }
        JsonNode quoteNode = elements.next();
        BigDecimal lastPrice = decimalOrNull(quoteNode.get("last_price"));
        if (lastPrice == null) {
            return Optional.empty();
        }
        BigDecimal prevClose = decimalOrNull(quoteNode.get("cp"));
        long volume = quoteNode.path("volume").asLong(0L);
        return Optional.of(new CachedQuote(
                symbol.toUpperCase(),
                instrumentKey,
                lastPrice,
                prevClose != null ? prevClose : lastPrice,
                volume,
                Instant.now(),
                false
        ));
    }

    @Override
    public List<CandleResponse> fetchCandles(String symbol, String instrumentKey, String range) {
        if (!hasToken()) {
            return yahooFallback.fetchCandles(symbol, range);
        }
        String encodedKey = URLEncoder.encode(instrumentKey, StandardCharsets.UTF_8);
        String normalizedRange = range == null ? "1M" : range.toUpperCase();
        String url = buildCandleUrl(encodedKey, normalizedRange);
        Optional<JsonNode> rootOpt = getJsonWithRetry(url);
        if (rootOpt.isEmpty()) {
            return yahooFallback.fetchCandles(symbol, range);
        }
        JsonNode candlesNode = rootOpt.get().path("data").path("candles");
        if (!candlesNode.isArray()) {
            return List.of();
        }
        List<CandleResponse> result = new ArrayList<>();
        for (JsonNode c : candlesNode) {
            if (c.isArray() && c.size() >= 6) {
                result.add(new CandleResponse(
                        c.get(0).asText(),
                        new BigDecimal(c.get(1).asText("0")),
                        new BigDecimal(c.get(2).asText("0")),
                        new BigDecimal(c.get(3).asText("0")),
                        new BigDecimal(c.get(4).asText("0")),
                        c.get(5).asLong(0L)
                ));
            }
        }
        Collections.reverse(result);
        return result;
    }

    @Override
    public List<CandleResponse> fetchCandlesByInterval(
            String symbol,
            String instrumentKey,
            String interval,
            String from,
            String to
    ) {
        if (!hasToken()) {
            return yahooFallback.fetchCandlesByInterval(symbol, interval, from, to);
        }
        String encodedKey = URLEncoder.encode(instrumentKey, StandardCharsets.UTF_8);
        String norm = interval == null ? "1D" : interval.trim();
        LocalDate today = LocalDate.now(IST);
        String toDate = (to != null && !to.isBlank()) ? to : today.toString();
        String fromDate = (from != null && !from.isBlank()) ? from : switch (norm) {
            case "1m" -> today.toString();
            case "5m", "15m" -> today.minusDays(5).toString();
            case "1h" -> today.minusMonths(1).toString();
            default -> today.minusMonths(6).toString();
        };

        String url = switch (norm) {
            case "1m" -> properties.baseUrl() + "/v3/historical-candle/intraday/" + encodedKey + "/minutes/1";
            case "5m" -> properties.baseUrl() + "/v3/historical-candle/" + encodedKey + "/minutes/5/" + toDate + "/" + fromDate;
            case "15m" -> properties.baseUrl() + "/v3/historical-candle/" + encodedKey + "/minutes/15/" + toDate + "/" + fromDate;
            case "1h" -> properties.baseUrl() + "/v3/historical-candle/" + encodedKey + "/hours/1/" + toDate + "/" + fromDate;
            default -> properties.baseUrl() + "/v3/historical-candle/" + encodedKey + "/days/1/" + toDate + "/" + fromDate;
        };

        Optional<JsonNode> rootOpt = getJsonWithRetry(url);
        if (rootOpt.isEmpty()) {
            return yahooFallback.fetchCandlesByInterval(symbol, interval, from, to);
        }
        JsonNode candlesNode = rootOpt.get().path("data").path("candles");
        if (!candlesNode.isArray()) {
            return List.of();
        }
        List<CandleResponse> result = new ArrayList<>();
        for (JsonNode c : candlesNode) {
            if (c.isArray() && c.size() >= 6) {
                result.add(new CandleResponse(
                        c.get(0).asText(),
                        new BigDecimal(c.get(1).asText("0")),
                        new BigDecimal(c.get(2).asText("0")),
                        new BigDecimal(c.get(3).asText("0")),
                        new BigDecimal(c.get(4).asText("0")),
                        c.get(5).asLong(0L)
                ));
            }
        }
        Collections.reverse(result);
        return result;
    }

    @Override
    public Optional<Boolean> fetchExchangeOpenStatus() {
        if (!hasToken()) {
            return Optional.empty();
        }
        String url = properties.baseUrl() + "/v2/market/status/NSE";
        Optional<JsonNode> rootOpt = getJsonWithRetry(url);
        if (rootOpt.isEmpty()) {
            return Optional.empty();
        }
        String status = rootOpt.get().path("data").path("status").asText("");
        if (status.isBlank()) {
            return Optional.empty();
        }
        return Optional.of("NORMAL_OPEN".equalsIgnoreCase(status) || "OPEN".equalsIgnoreCase(status));
    }

    @Override
    public Set<LocalDate> fetchMarketHolidays() {
        if (!hasToken()) {
            return Set.of();
        }
        String url = properties.baseUrl() + "/v2/market/holidays";
        Optional<JsonNode> rootOpt = getJsonWithRetry(url);
        if (rootOpt.isEmpty()) {
            return Set.of();
        }
        Set<LocalDate> holidays = new HashSet<>();
        JsonNode data = rootOpt.get().path("data");
        if (data.isArray()) {
            for (JsonNode entry : data) {
                String holidayType = entry.path("holiday_type").asText("");
                String dateStr = entry.path("date").asText("");
                if (!dateStr.isBlank() && ("TRADING_HOLIDAY".equalsIgnoreCase(holidayType) || holidayType.isBlank())) {
                    try {
                        holidays.add(LocalDate.parse(dateStr));
                    } catch (Exception ignored) {
                    }
                }
            }
        }
        return holidays;
    }

    private String buildCandleUrl(String encodedKey, String range) {
        LocalDate today = LocalDate.now(IST);
        return switch (range) {
            case "1D" -> properties.baseUrl() + "/v3/historical-candle/intraday/" + encodedKey + "/minutes/5";
            case "1W" -> properties.baseUrl() + "/v3/historical-candle/" + encodedKey
                    + "/minutes/30/" + today + "/" + today.minusDays(7);
            case "6M" -> properties.baseUrl() + "/v3/historical-candle/" + encodedKey
                    + "/days/1/" + today + "/" + today.minusMonths(6);
            case "1Y" -> properties.baseUrl() + "/v3/historical-candle/" + encodedKey
                    + "/days/1/" + today + "/" + today.minusYears(1);
            case "ALL" -> properties.baseUrl() + "/v3/historical-candle/" + encodedKey
                    + "/days/1/" + today + "/" + today.minusYears(5);
            default -> properties.baseUrl() + "/v3/historical-candle/" + encodedKey
                    + "/days/1/" + today + "/" + today.minusMonths(1);
        };
    }

    private Optional<JsonNode> getJsonWithRetry(String url) {
        int maxAttempts = 3;
        long backoffMs = 300L;
        for (int attempt = 1; attempt <= maxAttempts; attempt++) {
            throttle();
            try {
                HttpRequest request = HttpRequest.newBuilder()
                        .uri(URI.create(url))
                        .header("Accept", "application/json")
                        .header("Authorization", "Bearer " + properties.analyticsToken())
                        .timeout(Duration.ofSeconds(10))
                        .GET()
                        .build();
                HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
                if (response.statusCode() == 200) {
                    return Optional.of(objectMapper.readTree(response.body()));
                }
                if (response.statusCode() == 429 || response.statusCode() >= 500) {
                    log.warn("Upstox HTTP {} on {} (attempt {})", response.statusCode(), url, attempt);
                    Thread.sleep(backoffMs);
                    backoffMs *= 2;
                    continue;
                }
                log.warn("Upstox HTTP {} on {}: {}", response.statusCode(), url, response.body());
                return Optional.empty();
            } catch (InterruptedException ie) {
                Thread.currentThread().interrupt();
                return Optional.empty();
            } catch (Exception ex) {
                log.warn("Upstox request failed on {} (attempt {}): {}", url, attempt, ex.getMessage());
                try {
                    Thread.sleep(backoffMs);
                } catch (InterruptedException ie) {
                    Thread.currentThread().interrupt();
                    return Optional.empty();
                }
                backoffMs *= 2;
            }
        }
        return Optional.empty();
    }

    private void throttle() {
        int rps = Math.max(1, properties.rateLimitPerSecond());
        long minIntervalMs = 1000L / rps;
        synchronized (this) {
            long now = System.currentTimeMillis();
            long elapsed = now - lastRequestTimeMs.get();
            if (elapsed < minIntervalMs) {
                try {
                    Thread.sleep(minIntervalMs - elapsed);
                } catch (InterruptedException ie) {
                    Thread.currentThread().interrupt();
                }
            }
            lastRequestTimeMs.set(System.currentTimeMillis());
        }
    }

    private boolean hasToken() {
        return properties.analyticsToken() != null && !properties.analyticsToken().isBlank();
    }

    private BigDecimal decimalOrNull(JsonNode node) {
        if (node == null || node.isNull()) {
            return null;
        }
        return new BigDecimal(node.asText());
    }
}
