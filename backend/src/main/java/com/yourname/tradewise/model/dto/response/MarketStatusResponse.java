// Response DTO for NSE market open/closed status and UI labels; returned by StockController.
package com.yourname.tradewise.model.dto.response;

public record MarketStatusResponse(
        boolean marketOpen,
        String statusLabel,
        String badgeText,
        String quoteLabel
) {
}
