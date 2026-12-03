// Manages user watchlist items for Nifty 100 symbols; called by WatchlistController.
package com.yourname.tradewise.model.service;

import com.yourname.tradewise.integration.upstox.InstrumentLoader;
import com.yourname.tradewise.model.dto.response.QuoteResponse;
import com.yourname.tradewise.model.dto.response.WatchlistItemResponse;
import com.yourname.tradewise.model.entity.StockSectorMap;
import com.yourname.tradewise.model.entity.WatchlistItem;
import com.yourname.tradewise.model.repository.WatchlistRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class WatchlistService {

    private final WatchlistRepository watchlistRepository;
    private final InstrumentLoader instrumentLoader;
    private final StockService stockService;

    public WatchlistService(
            WatchlistRepository watchlistRepository,
            InstrumentLoader instrumentLoader,
            StockService stockService
    ) {
        this.watchlistRepository = watchlistRepository;
        this.instrumentLoader = instrumentLoader;
        this.stockService = stockService;
    }

    public List<WatchlistItemResponse> getWatchlist(Long userId) {
        return watchlistRepository.findByUserIdOrderByCreatedAtDesc(userId).stream()
                .map(item -> {
                    StockSectorMap meta = instrumentLoader.getMetadata(item.getSymbol()).orElse(null);
                    QuoteResponse quote = safeQuote(item.getSymbol());
                    return new WatchlistItemResponse(
                            item.getSymbol(),
                            meta != null ? meta.getCompanyName() : item.getSymbol(),
                            meta != null ? meta.getSector() : "Equity",
                            quote
                    );
                })
                .toList();
    }

    @Transactional
    public WatchlistItemResponse addSymbol(Long userId, String rawSymbol) {
        String symbol = rawSymbol.trim().toUpperCase();
        if (!instrumentLoader.isSupportedSymbol(symbol)) {
            throw new IllegalArgumentException("Unsupported NSE symbol: " + symbol);
        }
        if (watchlistRepository.findByUserIdAndSymbol(userId, symbol).isEmpty()) {
            WatchlistItem item = new WatchlistItem();
            item.setUserId(userId);
            item.setSymbol(symbol);
            watchlistRepository.save(item);
        }
        StockSectorMap meta = instrumentLoader.getMetadata(symbol).orElse(null);
        return new WatchlistItemResponse(
                symbol,
                meta != null ? meta.getCompanyName() : symbol,
                meta != null ? meta.getSector() : "Equity",
                safeQuote(symbol)
        );
    }

    @Transactional
    public void removeSymbol(Long userId, String rawSymbol) {
        watchlistRepository.deleteByUserIdAndSymbol(userId, rawSymbol.trim().toUpperCase());
    }

    private QuoteResponse safeQuote(String symbol) {
        try {
            return stockService.getQuote(symbol);
        } catch (Exception ex) {
            return null;
        }
    }
}
