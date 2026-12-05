// Fetches and caches OHLCV candle data by symbol and interval (1m, 5m, 15m, 1h, 1D) in UTC; called by StockController.
package com.yourname.tradewise.model.service;

import com.yourname.tradewise.cache.PriceCache;
import com.yourname.tradewise.config.UpstoxProperties;
import com.yourname.tradewise.integration.MarketDataProvider;
import com.yourname.tradewise.integration.upstox.InstrumentLoader;
import com.yourname.tradewise.model.dto.response.CandleResponse;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
public class CandleService {

    private final InstrumentLoader instrumentLoader;
    private final PriceCache priceCache;
    private final MarketDataProvider marketDataProvider;
    private final UpstoxProperties upstoxProperties;

    public CandleService(
            InstrumentLoader instrumentLoader,
            PriceCache priceCache,
            MarketDataProvider marketDataProvider,
            UpstoxProperties upstoxProperties
    ) {
        this.instrumentLoader = instrumentLoader;
        this.priceCache = priceCache;
        this.marketDataProvider = marketDataProvider;
        this.upstoxProperties = upstoxProperties;
    }

    public List<CandleResponse> getCandlesByInterval(
            String rawSymbol,
            String rawInterval,
            String from,
            String to
    ) {
        String symbol = rawSymbol.trim().toUpperCase();
        String interval = (rawInterval == null || rawInterval.isBlank()) ? "1D" : rawInterval.trim();
        String instrumentKey = instrumentLoader.getInstrumentKey(symbol)
                .orElseThrow(() -> new IllegalArgumentException("Unsupported NSE symbol: " + symbol));

        String cacheKey = "INT_" + interval + "_" + (from != null ? from : "") + "_" + (to != null ? to : "");
        int ttl = "1D".equalsIgnoreCase(interval)
                ? upstoxProperties.dailyCacheTtlSeconds()
                : upstoxProperties.intradayCacheTtlSeconds();

        Optional<List<CandleResponse>> fresh = priceCache.getFreshCandles(symbol, cacheKey, ttl);
        if (fresh.isPresent()) {
            return fresh.get();
        }

        List<CandleResponse> fetched = marketDataProvider.fetchCandlesByInterval(symbol, instrumentKey, interval, from, to);
        if (!fetched.isEmpty()) {
            priceCache.putCandles(symbol, cacheKey, fetched);
            return fetched;
        }
        return priceCache.getAnyCandles(symbol, cacheKey).orElse(List.of());
    }
}
