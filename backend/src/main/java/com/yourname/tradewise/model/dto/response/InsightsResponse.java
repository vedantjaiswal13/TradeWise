// Response DTO for behavioral trading insights, portfolio risk metrics, and today's mistake review; returned by InsightsController.
package com.yourname.tradewise.model.dto.response;

import java.math.BigDecimal;
import java.util.List;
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
        TodayReview todayReview,
        String disclaimer
) {
    public record MistakeItem(
            String rule,
            String severity,
            String detail
    ) {}

    public record TodayReview(
            int todayTradesCount,
            String summary,
            List<MistakeItem> mistakes,
            List<String> improvements
    ) {}
}
