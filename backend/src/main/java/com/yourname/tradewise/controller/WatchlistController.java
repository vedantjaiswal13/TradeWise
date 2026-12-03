// REST controller for user watchlist management; delegates to WatchlistService.
package com.yourname.tradewise.controller;

import com.yourname.tradewise.model.dto.request.WatchlistRequest;
import com.yourname.tradewise.model.dto.response.WatchlistItemResponse;
import com.yourname.tradewise.model.service.WatchlistService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/watchlist")
public class WatchlistController {

    private final WatchlistService watchlistService;

    public WatchlistController(WatchlistService watchlistService) {
        this.watchlistService = watchlistService;
    }

    @GetMapping
    public List<WatchlistItemResponse> getWatchlist(Authentication authentication) {
        Long userId = (Long) authentication.getPrincipal();
        return watchlistService.getWatchlist(userId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public WatchlistItemResponse add(Authentication authentication, @Valid @RequestBody WatchlistRequest request) {
        Long userId = (Long) authentication.getPrincipal();
        return watchlistService.addSymbol(userId, request.symbol());
    }

    @DeleteMapping("/{symbol}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void remove(Authentication authentication, @PathVariable String symbol) {
        Long userId = (Long) authentication.getPrincipal();
        watchlistService.removeSymbol(userId, symbol);
    }
}
