// Unit tests for TradeMetricsCalculator and RiskAndBehaviorCalculator formulas; executed by Maven Surefire.
package com.yourname.tradewise.model.service.calculator;

import com.yourname.tradewise.model.dto.response.HoldingResponse;
import com.yourname.tradewise.model.dto.response.InsightsResponse.TodayReview;
import com.yourname.tradewise.model.dto.response.PortfolioResponse;
import com.yourname.tradewise.model.entity.Order;
import com.yourname.tradewise.model.service.MarketHoursService;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZonedDateTime;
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

    @Test
    void detectsRevengeTradingAndOversizedPositionToday() throws Exception {
        TodayMistakeAnalyzer analyzer = new TodayMistakeAnalyzer();
        LocalDate day = LocalDate.of(2026, 12, 6);
        Instant t1 = ZonedDateTime.of(day.getYear(), day.getMonthValue(), day.getDayOfMonth(), 10, 0, 0, 0, MarketHoursService.IST).toInstant();
        Instant t2 = t1.plusSeconds(600); // 10 minutes later

        Order lossSell = new Order();
        lossSell.setSymbol("TCS");
        lossSell.setSide("SELL");
        lossSell.setGrossAmount(new BigDecimal("100000"));
        lossSell.setTotalCharges(new BigDecimal("100"));
        lossSell.setRealizedPnl(new BigDecimal("-2500"));
        setCreatedAt(lossSell, t1);

        Order bigBuy = new Order();
        bigBuy.setSymbol("RELIANCE");
        bigBuy.setSide("BUY");
        bigBuy.setGrossAmount(new BigDecimal("300000"));
        bigBuy.setTotalCharges(new BigDecimal("200"));
        setCreatedAt(bigBuy, t2);

        PortfolioResponse portfolio = new PortfolioResponse(
                new BigDecimal("700000"),
                new BigDecimal("1000000"),
                new BigDecimal("300000"),
                new BigDecimal("1000000"),
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                true,
                List.of(),
                List.of()
        );

        TodayReview review = analyzer.analyzeForDate(
                List.of(lossSell, bigBuy), portfolio, "Energy", new BigDecimal("100"), day);

        assertEquals(2, review.todayTradesCount());
        assertTrue(review.mistakes().stream().anyMatch(m -> m.rule().equals("Revenge Trading")));
        assertTrue(review.mistakes().stream().anyMatch(m -> m.rule().equals("Oversized Position")));
        assertFalse(review.improvements().isEmpty());
    }

    private void setCreatedAt(Order o, Instant ts) throws Exception {
        Field f = Order.class.getDeclaredField("createdAt");
        f.setAccessible(true);
        f.set(o, ts);
    }
}
