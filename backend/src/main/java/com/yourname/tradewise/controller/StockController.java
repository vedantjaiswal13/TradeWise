// REST controller for Nifty 100 search, market status, stock quotes, and chart candles; delegates to StockService and MarketHoursService.
package com.yourname.tradewise.controller;

import com.yourname.tradewise.model.dto.response.CandleResponse;
import com.yourname.tradewise.model.dto.response.MarketStatusResponse;
import com.yourname.tradewise.model.dto.response.QuoteResponse;
import com.yourname.tradewise.model.dto.response.StockSearchResponse;
import com.yourname.tradewise.model.service.MarketHoursService;
import com.yourname.tradewise.model.service.StockService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/stocks")
public class StockController {

    private final StockService stockService;
    private final MarketHoursService marketHoursService;

    public StockController(StockService stockService, MarketHoursService marketHoursService) {
        this.stockService = stockService;
        this.marketHoursService = marketHoursService;
    }

    @GetMapping("/search")
    public List<StockSearchResponse> search(@RequestParam(name = "q", defaultValue = "") String query) {
        return stockService.search(query);
    }

    @GetMapping("/market-status")
    public MarketStatusResponse marketStatus() {
        return marketHoursService.getMarketStatus();
    }

    @GetMapping("/{symbol}/quote")
    public QuoteResponse quote(@PathVariable String symbol) {
        return stockService.getQuote(symbol);
    }

    @GetMapping("/{symbol}/candles")
    public List<CandleResponse> candles(
            @PathVariable String symbol,
            @RequestParam(name = "range", defaultValue = "1M") String range
    ) {
        return stockService.getCandles(symbol, range);
    }
}
