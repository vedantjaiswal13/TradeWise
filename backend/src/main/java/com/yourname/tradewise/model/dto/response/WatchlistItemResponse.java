// Response DTO for a watchlisted stock with latest quote; returned by WatchlistController.
package com.yourname.tradewise.model.dto.response;

public record WatchlistItemResponse(
        String symbol,
        String companyName,
        String sector,
        QuoteResponse quote
) {
}
