// Unit tests for TradeMetricsCalculator and RiskAndBehaviorCalculator formulas; executed by Maven Surefire.
package com.yourname.tradewise.model.service.calculator;

import com.yourname.tradewise.model.dto.response.HoldingResponse;
import com.yourname.tradewise.model.entity.Order;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class InsightsCalculatorTest {

    private final TradeMetricsCalculator metrics = new TradeMetricsCalculator();
    private final RiskAndBehaviorCalculator risk = new RiskAndBehaviorCalculator();

    @Test
    void winRateAndProfitFactorFromRealizedPnl() {
        List<Order> trades = List.of(
                sellWithPnl("1000.0000"),
                sellWithPnl("2000.0000"),
                sellWithPnl("-1000.0000"),
                sellWithPnl("500.0000"),
                sellWithPnl("-500.0000")
        );

        assertEquals(new BigDecimal("60.0"), metrics.calculateWinRate(trades));
        assertEquals(new BigDecimal("2.33"), metrics.calculateProfitFactor(trades));
    }

    @Test
    void riskIndexReflectsConcentrationAndEquityRatio() {
        HoldingResponse single = new HoldingResponse(
                "RELIANCE", "Reliance Industries Ltd.", "Energy", 100,
                new BigDecimal("2500"), new BigDecimal("2500"),
                new BigDecimal("250000"), BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, false);

        int concentratedRisk = risk.calculateRiskIndex(
                List.of(single),
                new BigDecimal("300000"),
                new BigDecimal("250000"),
                new BigDecimal("100.0")
        );
        int emptyRisk = risk.calculateRiskIndex(
                List.of(),
                new BigDecimal("1000000"),
                BigDecimal.ZERO,
                BigDecimal.ZERO
        );

        assertTrue(concentratedRisk >= 75);
        assertEquals(10, emptyRisk);
    }

    private Order sellWithPnl(String pnl) {
        Order o = new Order();
        o.setSide("SELL");
        o.setRealizedPnl(new BigDecimal(pnl));
        return o;
    }
}
