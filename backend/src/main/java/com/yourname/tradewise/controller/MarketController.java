// REST controller for live market indices, Nifty 100 stock list, and top movers; delegates to MarketService.
package com.yourname.tradewise.controller;

import com.yourname.tradewise.model.dto.response.IndexResponse;
import com.yourname.tradewise.model.dto.response.MoverResponse;
import com.yourname.tradewise.model.dto.response.QuoteResponse;
import com.yourname.tradewise.model.service.MarketService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/market")
public class MarketController {

    private final MarketService marketService;

    public MarketController(MarketService marketService) {
        this.marketService = marketService;
    }

    @GetMapping("/indices")
    public List<IndexResponse> indices() {
        return marketService.getIndices();
    }

    @GetMapping("/stocks")
    public List<QuoteResponse> stocks(
            @RequestParam(name = "sort", defaultValue = "") String sort,
            @RequestParam(name = "q", defaultValue = "") String query
    ) {
        return marketService.getStocks(sort, query);
    }

    @GetMapping("/movers")
    public MoverResponse movers() {
        return marketService.getMovers();
    }
}
