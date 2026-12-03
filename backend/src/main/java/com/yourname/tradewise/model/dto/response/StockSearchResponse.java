// Response DTO for Nifty 100 stock search results; returned by StockController.search.
package com.yourname.tradewise.model.dto.response;

public record StockSearchResponse(
        String symbol,
        String companyName,
        String sector,
        String instrumentKey
) {
}
