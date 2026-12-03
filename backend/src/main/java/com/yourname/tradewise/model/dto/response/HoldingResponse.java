// Response DTO for a user's stock holding with live valuation; embedded in PortfolioResponse.
package com.yourname.tradewise.model.dto.response;

import java.math.BigDecimal;

public record HoldingResponse(
        String symbol,
        String companyName,
        String sector,
        Integer quantity,
        BigDecimal avgPrice,
        BigDecimal currentPrice,
        BigDecimal marketValue,
        BigDecimal unrealizedPnl,
        BigDecimal unrealizedPnlPercent,
        BigDecimal dayChangePercent,
        boolean stale
) {
}
