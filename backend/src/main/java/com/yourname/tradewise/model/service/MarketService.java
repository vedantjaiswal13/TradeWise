// Aggregates live Nifty 100 quotes, market indices (Nifty 50, Nifty Bank, Sensex), and top movers; called by MarketController.
package com.yourname.tradewise.model.service;

import com.yourname.tradewise.cache.PriceCache;
import com.yourname.tradewise.cache.PriceCache.CachedQuote;
import com.yourname.tradewise.config.UpstoxProperties;
import com.yourname.tradewise.integration.MarketDataProvider;
import com.yourname.tradewise.integration.upstox.InstrumentLoader;
import com.yourname.tradewise.model.dto.response.IndexResponse;
import com.yourname.tradewise.model.dto.response.MoverResponse;
import com.yourname.tradewise.model.dto.response.QuoteResponse;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
public class MarketService {

    public record IndexDef(String symbol, String name, String instrumentKey) {}

    public static final List<IndexDef> INDICES = List.of(
            new IndexDef("NIFTY50", "Nifty 50", "NSE_INDEX|Nifty 50"),
            new IndexDef("BANKNIFTY", "Nifty Bank", "NSE_INDEX|Nifty Bank"),
            new IndexDef("SENSEX", "Sensex", "BSE_INDEX|SENSEX")
    );

    private final InstrumentLoader instrumentLoader;
    private final PriceCache priceCache;
    private final MarketDataProvider marketDataProvider;
    private final StockService stockService;
    private final MarketHoursService marketHoursService;
    private final UpstoxProperties upstoxProperties;

    public MarketService(
            InstrumentLoader instrumentLoader,
            PriceCache priceCache,
            MarketDataProvider marketDataProvider,
            StockService stockService,
            MarketHoursService marketHoursService,
            UpstoxProperties upstoxProperties
    ) {
        this.instrumentLoader = instrumentLoader;
        this.priceCache = priceCache;
        this.marketDataProvider = marketDataProvider;
        this.stockService = stockService;
        this.marketHoursService = marketHoursService;
        this.upstoxProperties = upstoxProperties;
    }

    public List<IndexResponse> getIndices() {
        boolean open = marketHoursService.isMarketOpen();
        String label = open ? "Live quote" : "Last close";
        List<IndexResponse> result = new ArrayList<>();

        for (IndexDef def : INDICES) {
            Optional<CachedQuote> cached = priceCache.getQuote(def.symbol());
            boolean needsFetch = cached.isEmpty()
                    || (!cached.get().fromStream() && cached.get().isExpired(upstoxProperties.ltpCacheTtlSeconds()));
            CachedQuote quote = cached.orElse(null);
            if (needsFetch) {
                Optional<CachedQuote> fetched = marketDataProvider.fetchLtpQuote(def.symbol(), def.instrumentKey());
                if (fetched.isPresent()) {
                    quote = fetched.get();
                    priceCache.putQuote(quote);
                }
            }
            if (quote != null) {
                BigDecimal prev = quote.previousClose() != null ? quote.previousClose() : quote.lastPrice();
                BigDecimal change = quote.lastPrice().subtract(prev).setScale(2, RoundingMode.HALF_UP);
                BigDecimal pct = prev.compareTo(BigDecimal.ZERO) > 0
                        ? change.multiply(BigDecimal.valueOf(100)).divide(prev, 2, RoundingMode.HALF_UP)
                        : BigDecimal.ZERO;
                result.add(new IndexResponse(
                        def.symbol(), def.name(), quote.lastPrice().setScale(2, RoundingMode.HALF_UP),
                        change, pct, open, label, quote.updatedAt()));
            }
        }
        return result;
    }

    public List<QuoteResponse> getStocks(String sort, String query) {
        String q = query == null ? "" : query.trim().toLowerCase();
        List<QuoteResponse> list = new ArrayList<>();

        for (String symbol : instrumentLoader.getAllSymbols()) {
            var meta = instrumentLoader.getMetadata(symbol).orElse(null);
            if (!q.isEmpty()) {
                boolean matchesSym = symbol.toLowerCase().contains(q);
                boolean matchesName = meta != null && meta.getCompanyName().toLowerCase().contains(q);
                if (!matchesSym && !matchesName) {
                    continue;
                }
            }
            Optional<CachedQuote> cached = priceCache.getQuote(symbol);
            if (cached.isPresent()) {
                list.add(stockService.toQuoteResponse(cached.get(), false));
            } else if (!q.isEmpty() || list.size() < 20) {
                try {
                    list.add(stockService.getQuote(symbol));
                } catch (Exception ignored) {
                }
            }
        }

        Comparator<QuoteResponse> cmp = switch (sort == null ? "" : sort.toLowerCase()) {
            case "gainers" -> Comparator.comparing(QuoteResponse::changePercent).reversed();
            case "losers" -> Comparator.comparing(QuoteResponse::changePercent);
            case "volume" -> Comparator.comparingLong(QuoteResponse::volume).reversed();
            default -> Comparator.comparing(QuoteResponse::symbol);
        };
        list.sort(cmp);
        return list;
    }

    public MoverResponse getMovers() {
        List<QuoteResponse> all = getStocks("gainers", "");
        List<QuoteResponse> gainers = all.stream().limit(5).toList();
        List<QuoteResponse> losers = all.stream()
                .sorted(Comparator.comparing(QuoteResponse::changePercent))
                .limit(5)
                .toList();
        return new MoverResponse(gainers, losers);
    }

    public static Map<String, String> indexKeyMap() {
        return Map.of(
                "NIFTY50", "NSE_INDEX|Nifty 50",
                "BANKNIFTY", "NSE_INDEX|Nifty Bank",
                "SENSEX", "BSE_INDEX|SENSEX"
        );
    }
}
