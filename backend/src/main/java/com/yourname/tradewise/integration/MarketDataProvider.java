// Abstraction for external market data providers; implemented by UpstoxProvider and called by StockService and MarketHoursService.
package com.yourname.tradewise.integration;

import com.yourname.tradewise.cache.PriceCache.CachedQuote;
import com.yourname.tradewise.model.dto.response.CandleResponse;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Set;

public interface MarketDataProvider {
    Optional<CachedQuote> fetchLtpQuote(String symbol, String instrumentKey);
    List<CandleResponse> fetchCandles(String symbol, String instrumentKey, String range);
    List<CandleResponse> fetchCandlesByInterval(String symbol, String instrumentKey, String interval, String from, String to);
    Optional<Boolean> fetchExchangeOpenStatus();
    Set<LocalDate> fetchMarketHolidays();
}
