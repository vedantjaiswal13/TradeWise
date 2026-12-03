// Response DTO for live or cached stock quote with market state labels; returned by StockController and pushed over WebSocket.
package com.yourname.tradewise.model.dto.response;

import java.math.BigDecimal;
import java.time.Instant;

public record QuoteResponse(
        String symbol,
        String companyName,
        String sector,
        String instrumentKey,
        BigDecimal lastPrice,
        BigDecimal previousClose,
        BigDecimal change,
        BigDecimal changePercent,
        long volume,
        boolean stale,
        boolean marketOpen,
        String quoteLabel,
        Instant timestamp
) {
}
