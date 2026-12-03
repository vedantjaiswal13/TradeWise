// Thread-safe in-memory cache for latest stock quotes and historical chart candles; used by StockService, TradingService, and UpstoxFeedClient.
package com.yourname.tradewise.cache;

import com.yourname.tradewise.model.dto.response.CandleResponse;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class PriceCache {

    public record CachedQuote(
            String symbol,
            String instrumentKey,
            BigDecimal lastPrice,
            BigDecimal previousClose,
            long volume,
            Instant updatedAt,
            boolean fromStream
    ) {
        public boolean isExpired(int ttlSeconds) {
            return updatedAt.plusSeconds(ttlSeconds).isBefore(Instant.now());
        }
    }

    private record CachedCandles(List<CandleResponse> candles, Instant updatedAt) {
        boolean isExpired(int ttlSeconds) {
            return updatedAt.plusSeconds(ttlSeconds).isBefore(Instant.now());
        }
    }

    private final Map<String, CachedQuote> quotes = new ConcurrentHashMap<>();
    private final Map<String, CachedCandles> candles = new ConcurrentHashMap<>();

    public void putQuote(CachedQuote quote) {
        if (quote != null && quote.symbol() != null) {
            quotes.put(quote.symbol().toUpperCase(), quote);
        }
    }

    public Optional<CachedQuote> getQuote(String symbol) {
        if (symbol == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(quotes.get(symbol.toUpperCase()));
    }

    public void putCandles(String symbol, String range, List<CandleResponse> data) {
        if (symbol != null && range != null && data != null) {
            candles.put(candleKey(symbol, range), new CachedCandles(List.copyOf(data), Instant.now()));
        }
    }

    public Optional<List<CandleResponse>> getFreshCandles(String symbol, String range, int ttlSeconds) {
        CachedCandles entry = candles.get(candleKey(symbol, range));
        if (entry != null && !entry.isExpired(ttlSeconds)) {
            return Optional.of(entry.candles());
        }
        return Optional.empty();
    }

    public Optional<List<CandleResponse>> getAnyCandles(String symbol, String range) {
        CachedCandles entry = candles.get(candleKey(symbol, range));
        return entry == null ? Optional.empty() : Optional.of(entry.candles());
    }

    private String candleKey(String symbol, String range) {
        return symbol.toUpperCase() + ":" + range.toUpperCase();
    }
}
