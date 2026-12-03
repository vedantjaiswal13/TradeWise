// Provides Nifty 100 stock search, cached/live quotes with stale fallback, and chart candles; called by StockController, TradingService, PortfolioService, and WatchlistService.
package com.yourname.tradewise.model.service;

import com.yourname.tradewise.cache.PriceCache;
import com.yourname.tradewise.cache.PriceCache.CachedQuote;
import com.yourname.tradewise.config.UpstoxProperties;
import com.yourname.tradewise.integration.MarketDataProvider;
import com.yourname.tradewise.integration.upstox.InstrumentLoader;
import com.yourname.tradewise.model.dto.response.CandleResponse;
import com.yourname.tradewise.model.dto.response.QuoteResponse;
import com.yourname.tradewise.model.dto.response.StockSearchResponse;
import com.yourname.tradewise.model.entity.StockSectorMap;
import com.yourname.tradewise.model.repository.StockSectorRepository;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Optional;

@Service
public class StockService {

    private final StockSectorRepository sectorRepository;
    private final InstrumentLoader instrumentLoader;
    private final PriceCache priceCache;
    private final MarketDataProvider marketDataProvider;
    private final MarketHoursService marketHoursService;
    private final UpstoxProperties upstoxProperties;

    public StockService(
            StockSectorRepository sectorRepository,
            InstrumentLoader instrumentLoader,
            PriceCache priceCache,
            MarketDataProvider marketDataProvider,
            MarketHoursService marketHoursService,
            UpstoxProperties upstoxProperties
    ) {
        this.sectorRepository = sectorRepository;
        this.instrumentLoader = instrumentLoader;
        this.priceCache = priceCache;
        this.marketDataProvider = marketDataProvider;
        this.marketHoursService = marketHoursService;
        this.upstoxProperties = upstoxProperties;
    }

    public List<StockSearchResponse> search(String query) {
        String q = query == null ? "" : query.trim();
        List<StockSectorMap> rows = q.isEmpty()
                ? sectorRepository.findAll().stream().limit(20).toList()
                : sectorRepository.findBySymbolContainingIgnoreCaseOrCompanyNameContainingIgnoreCase(q, q);
        return rows.stream()
                .map(row -> new StockSearchResponse(
                        row.getSymbol(),
                        row.getCompanyName(),
                        row.getSector(),
                        instrumentLoader.getInstrumentKey(row.getSymbol())
                                .orElse("NSE_EQ|" + row.getIsin())
                ))
                .toList();
    }

    public QuoteResponse getQuote(String rawSymbol) {
        String symbol = rawSymbol.trim().toUpperCase();
        String instrumentKey = instrumentLoader.getInstrumentKey(symbol)
                .orElseThrow(() -> new IllegalArgumentException("Unsupported NSE symbol: " + symbol));

        Optional<CachedQuote> cachedOpt = priceCache.getQuote(symbol);
        boolean needsRestFetch = cachedOpt.isEmpty()
                || (!cachedOpt.get().fromStream() && cachedOpt.get().isExpired(upstoxProperties.ltpCacheTtlSeconds()));

        boolean stale = false;
        CachedQuote quote;
        if (needsRestFetch) {
            Optional<CachedQuote> fetched = marketDataProvider.fetchLtpQuote(symbol, instrumentKey);
            if (fetched.isPresent()) {
                quote = fetched.get();
                priceCache.putQuote(quote);
            } else if (cachedOpt.isPresent()) {
                quote = cachedOpt.get();
                stale = true;
            } else {
                throw new IllegalStateException("Quote unavailable for " + symbol + ". Check UPSTOX_ANALYTICS_TOKEN.");
            }
        } else {
            quote = cachedOpt.get();
        }

        return toQuoteResponse(quote, stale);
    }

    public List<CandleResponse> getCandles(String rawSymbol, String rawRange) {
        String symbol = rawSymbol.trim().toUpperCase();
        String range = (rawRange == null || rawRange.isBlank()) ? "1M" : rawRange.trim().toUpperCase();
        String instrumentKey = instrumentLoader.getInstrumentKey(symbol)
                .orElseThrow(() -> new IllegalArgumentException("Unsupported NSE symbol: " + symbol));

        int ttl = "1D".equals(range)
                ? upstoxProperties.intradayCacheTtlSeconds()
                : upstoxProperties.dailyCacheTtlSeconds();

        Optional<List<CandleResponse>> fresh = priceCache.getFreshCandles(symbol, range, ttl);
        if (fresh.isPresent()) {
            return fresh.get();
        }

        List<CandleResponse> fetched = marketDataProvider.fetchCandles(symbol, instrumentKey, range);
        if (!fetched.isEmpty()) {
            priceCache.putCandles(symbol, range, fetched);
            return fetched;
        }

        return priceCache.getAnyCandles(symbol, range).orElse(List.of());
    }

    public QuoteResponse toQuoteResponse(CachedQuote quote, boolean stale) {
        StockSectorMap meta = instrumentLoader.getMetadata(quote.symbol()).orElse(null);
        String companyName = meta != null ? meta.getCompanyName() : quote.symbol();
        String sector = meta != null ? meta.getSector() : "Equity";

        BigDecimal prevClose = quote.previousClose() != null ? quote.previousClose() : quote.lastPrice();
        BigDecimal change = quote.lastPrice().subtract(prevClose).setScale(4, RoundingMode.HALF_UP);
        BigDecimal changePercent = prevClose.compareTo(BigDecimal.ZERO) > 0
                ? change.multiply(BigDecimal.valueOf(100)).divide(prevClose, 2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO;

        boolean marketOpen = marketHoursService.isMarketOpen();
        String quoteLabel = marketOpen ? "Live quote" : "Last close";

        return new QuoteResponse(
                quote.symbol(),
                companyName,
                sector,
                quote.instrumentKey(),
                quote.lastPrice(),
                prevClose,
                change,
                changePercent,
                quote.volume(),
                stale,
                marketOpen,
                quoteLabel,
                quote.updatedAt()
        );
    }
}
