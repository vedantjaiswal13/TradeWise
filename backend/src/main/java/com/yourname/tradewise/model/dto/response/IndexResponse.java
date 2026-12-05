// Response DTO for market index ticker (Nifty 50, Nifty Bank, Sensex); returned by MarketController.
package com.yourname.tradewise.model.dto.response;

import java.math.BigDecimal;
import java.time.Instant;

public record IndexResponse(
        String symbol,
        String name,
        BigDecimal value,
        BigDecimal change,
        BigDecimal changePercent,
        boolean marketOpen,
        String quoteLabel,
        Instant timestamp
) {
}
