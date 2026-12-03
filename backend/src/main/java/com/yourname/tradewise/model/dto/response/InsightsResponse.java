// Response DTO for behavioral trading insights and portfolio risk metrics; returned by InsightsController.
package com.yourname.tradewise.model.dto.response;

import java.math.BigDecimal;
import java.util.Map;

public record InsightsResponse(
        boolean enoughTrades,
        int closedTradesCount,
        String statusMessage,
        BigDecimal winRate,
        BigDecimal profitFactor,
        int riskIndex,
        String riskLabel,
        int behaviorScore,
        String topSector,
        BigDecimal topSectorPercent,
        Map<String, BigDecimal> sectorAllocation,
        BigDecimal lossCutSpeedPercent,
        BigDecimal preservedCapital,
        String disclaimer
) {
}
