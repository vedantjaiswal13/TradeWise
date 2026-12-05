// Free, no-KYC Yahoo Finance NSE market data fallback (.NS symbols); called by UpstoxProvider when UPSTOX_ANALYTICS_TOKEN is not set.
package com.yourname.tradewise.integration.yahoo;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.yourname.tradewise.cache.PriceCache.CachedQuote;
import com.yourname.tradewise.model.dto.response.CandleResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Component
public class YahooFinanceProvider {

    private static final Logger log = LoggerFactory.getLogger(YahooFinanceProvider.class);
    private static final String BASE_URL = "https://query1.finance.yahoo.com/v8/finance/chart/";

    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;

    public YahooFinanceProvider(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .build();
    }

    public Optional<CachedQuote> fetchLtpQuote(String symbol, String instrumentKey) {
        String yahooSymbol = toYahooSymbol(symbol);
        String url = BASE_URL + URLEncoder.encode(yahooSymbol, StandardCharsets.UTF_8) + "?interval=1m&range=1d";
        Optional<JsonNode> rootOpt = fetchJson(url);
        if (rootOpt.isEmpty()) {
            return Optional.empty();
        }
        JsonNode result = rootOpt.get().path("chart").path("result");
        if (!result.isArray() || result.isEmpty()) {
            return Optional.empty();
        }
        JsonNode meta = result.get(0).path("meta");
        BigDecimal price = decimalOrNull(meta.get("regularMarketPrice"));
        if (price == null) {
            return Optional.empty();
        }
        BigDecimal prevClose = decimalOrNull(meta.get("chartPreviousClose"));
        if (prevClose == null) {
            prevClose = decimalOrNull(meta.get("previousClose"));
        }
        long volume = meta.path("regularMarketVolume").asLong(0L);
        return Optional.of(new CachedQuote(
                symbol.toUpperCase(),
                instrumentKey,
                price.setScale(4, RoundingMode.HALF_UP),
                (prevClose != null ? prevClose : price).setScale(4, RoundingMode.HALF_UP),
                volume,
                Instant.now(),
                false
        ));
    }

    public List<CandleResponse> fetchCandlesByInterval(String symbol, String interval, String from, String to) {
        String yahooSymbol = toYahooSymbol(symbol);
        String norm = interval == null ? "1D" : interval.trim();
        String query = switch (norm) {
            case "1m" -> "?interval=1m&range=1d";
            case "5m" -> "?interval=5m&range=5d";
            case "15m" -> "?interval=15m&range=5d";
            case "1h" -> "?interval=60m&range=1mo";
            default -> "?interval=1d&range=6mo";
        };
        return fetchCandlesFromQuery(yahooSymbol, query);
    }

    public List<CandleResponse> fetchCandles(String symbol, String range) {
        String yahooSymbol = toYahooSymbol(symbol);
        String normalized = range == null ? "1M" : range.toUpperCase();
        String query = switch (normalized) {
            case "1D" -> "?interval=5m&range=1d";
            case "1W" -> "?interval=30m&range=5d";
            case "6M" -> "?interval=1d&range=6mo";
            case "1Y" -> "?interval=1d&range=1y";
            case "ALL" -> "?interval=1wk&range=5y";
            default -> "?interval=1d&range=1mo";
        };
        return fetchCandlesFromQuery(yahooSymbol, query);
    }

    private List<CandleResponse> fetchCandlesFromQuery(String yahooSymbol, String query) {
        String url = BASE_URL + URLEncoder.encode(yahooSymbol, StandardCharsets.UTF_8) + query;
        Optional<JsonNode> rootOpt = fetchJson(url);
        if (rootOpt.isEmpty()) {
            return List.of();
        }
        JsonNode result = rootOpt.get().path("chart").path("result");
        if (!result.isArray() || result.isEmpty()) {
            return List.of();
        }
        JsonNode chart = result.get(0);
        JsonNode timestamps = chart.path("timestamp");
        JsonNode quote = chart.path("indicators").path("quote");
        if (!timestamps.isArray() || !quote.isArray() || quote.isEmpty()) {
            return List.of();
        }
        JsonNode q = quote.get(0);
        JsonNode opens = q.path("open");
        JsonNode highs = q.path("high");
        JsonNode lows = q.path("low");
        JsonNode closes = q.path("close");
        JsonNode volumes = q.path("volume");

        List<CandleResponse> candles = new ArrayList<>();
        for (int i = 0; i < timestamps.size(); i++) {
            BigDecimal close = decimalOrNull(closes.get(i));
            if (close == null) {
                continue;
            }
            BigDecimal open = decimalOrNull(opens.get(i));
            BigDecimal high = decimalOrNull(highs.get(i));
            BigDecimal low = decimalOrNull(lows.get(i));
            long vol = volumes.get(i) != null && !volumes.get(i).isNull() ? volumes.get(i).asLong(0L) : 0L;
            String ts = Instant.ofEpochSecond(timestamps.get(i).asLong()).toString();
            candles.add(new CandleResponse(
                    ts,
                    (open != null ? open : close).setScale(4, RoundingMode.HALF_UP),
                    (high != null ? high : close).setScale(4, RoundingMode.HALF_UP),
                    (low != null ? low : close).setScale(4, RoundingMode.HALF_UP),
                    close.setScale(4, RoundingMode.HALF_UP),
                    vol
            ));
        }
        return candles;
    }

    private String toYahooSymbol(String symbol) {
        String s = symbol.trim().toUpperCase();
        if ("NIFTY50".equals(s) || "^NSEI".equals(s)) {
            return "^NSEI";
        }
        if ("BANKNIFTY".equals(s) || "^NSEBANK".equals(s)) {
            return "^NSEBANK";
        }
        if ("SENSEX".equals(s) || "^BSESN".equals(s)) {
            return "^BSESN";
        }
        return s.endsWith(".NS") ? s : s + ".NS";
    }

    private Optional<JsonNode> fetchJson(String url) {
        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .header("User-Agent", "Mozilla/5.0")
                    .header("Accept", "application/json")
                    .timeout(Duration.ofSeconds(10))
                    .GET()
                    .build();
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() == 200) {
                return Optional.of(objectMapper.readTree(response.body()));
            }
            log.warn("Yahoo Finance HTTP {} on {}", response.statusCode(), url);
        } catch (Exception ex) {
            log.warn("Yahoo Finance request failed on {}: {}", url, ex.getMessage());
        }
        return Optional.empty();
    }

    private BigDecimal decimalOrNull(JsonNode node) {
        if (node == null || node.isNull()) {
            return null;
        }
        return new BigDecimal(node.asText());
    }
}
