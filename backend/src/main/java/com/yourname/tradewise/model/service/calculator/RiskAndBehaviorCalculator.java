// Computes portfolio risk index (0-100) and behavior score (0-100) from real holdings and trade history; called by InsightsService.
package com.yourname.tradewise.model.service.calculator;

import com.yourname.tradewise.model.dto.response.HoldingResponse;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

@Component
public class RiskAndBehaviorCalculator {

    public int calculateRiskIndex(
            List<HoldingResponse> holdings,
            BigDecimal netWorth,
            BigDecimal holdingsValue,
            BigDecimal topSectorPercent
    ) {
        if (holdings.isEmpty() || netWorth.compareTo(BigDecimal.ZERO) <= 0) {
            return 10;
        }
        BigDecimal equityRatio = holdingsValue.divide(netWorth, 4, RoundingMode.HALF_UP);
        double equityScore = equityRatio.doubleValue() * 40.0;

        double hhi = 0.0;
        if (holdingsValue.compareTo(BigDecimal.ZERO) > 0) {
            for (HoldingResponse h : holdings) {
                double w = h.marketValue().divide(holdingsValue, 4, RoundingMode.HALF_UP).doubleValue();
                hhi += w * w;
            }
        }
        double concentrationScore = hhi * 35.0;
        double sectorScore = (topSectorPercent.doubleValue() / 100.0) * 25.0;

        int raw = (int) Math.round(equityScore + concentrationScore + sectorScore);
        return Math.max(5, Math.min(100, raw));
    }

    public String classifyRisk(int riskIndex, String topSector) {
        String tier = riskIndex >= 70
                ? "Aggressive"
                : (riskIndex >= 40 ? "Moderate-Aggressive" : "Conservative");
        if (topSector != null && !topSector.isBlank() && !"None".equals(topSector)) {
            return tier + " · " + topSector + " Heavy";
        }
        return tier;
    }

    public int calculateBehaviorScore(
            BigDecimal winRate,
            BigDecimal profitFactor,
            int riskIndex,
            BigDecimal lossCutSpeedPercent
    ) {
        double winComponent = (winRate.doubleValue() / 100.0) * 35.0;
        double pfComponent = Math.min(2.5, profitFactor.doubleValue()) / 2.5 * 30.0;
        double riskPenalty = Math.max(0.0, (riskIndex - 60) * 0.3);
        double disciplineBonus = Math.max(-10.0, Math.min(20.0, lossCutSpeedPercent.doubleValue() * 0.5));
        int score = (int) Math.round(25.0 + winComponent + pfComponent + disciplineBonus - riskPenalty);
        return Math.max(0, Math.min(100, score));
    }
}
