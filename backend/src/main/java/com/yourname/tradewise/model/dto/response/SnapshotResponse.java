// Response DTO for daily portfolio net worth chart point; embedded in PortfolioResponse.
package com.yourname.tradewise.model.dto.response;

import java.math.BigDecimal;
import java.time.LocalDate;

public record SnapshotResponse(
        LocalDate date,
        BigDecimal netWorth,
        BigDecimal cashBalance,
        BigDecimal holdingsValue
) {
}
