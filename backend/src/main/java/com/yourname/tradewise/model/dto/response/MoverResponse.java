// Response DTO for top 5 market gainers and top 5 losers; returned by MarketController.
package com.yourname.tradewise.model.dto.response;

import java.util.List;

public record MoverResponse(
        List<QuoteResponse> gainers,
        List<QuoteResponse> losers
) {
}
