// Computes real behavioral insights, sector concentration, risk index, and loss-cut discipline; called by InsightsController.
package com.yourname.tradewise.model.service;

import com.yourname.tradewise.model.dto.response.HoldingResponse;
import com.yourname.tradewise.model.dto.response.InsightsResponse;
import com.yourname.tradewise.model.dto.response.InsightsResponse.TodayReview;
import com.yourname.tradewise.model.dto.response.PortfolioResponse;
import com.yourname.tradewise.model.entity.Order;
import com.yourname.tradewise.model.entity.StockSectorMap;
import com.yourname.tradewise.model.repository.OrderRepository;
import com.yourname.tradewise.model.repository.StockSectorRepository;
import com.yourname.tradewise.model.service.calculator.RiskAndBehaviorCalculator;
import com.yourname.tradewise.model.service.calculator.TodayMistakeAnalyzer;
import com.yourname.tradewise.model.service.calculator.TradeMetricsCalculator;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class InsightsService {

    private static final String DISCLAIMER = "Educational simulation. Not investment advice.";
    private static final int MIN_CLOSED_TRADES = 5;

    private final PortfolioService portfolioService;
    private final OrderRepository orderRepository;
    private final StockSectorRepository sectorRepository;
    private final TradeMetricsCalculator metricsCalculator;
    private final RiskAndBehaviorCalculator riskCalculator;
    private final TodayMistakeAnalyzer todayMistakeAnalyzer;

    public InsightsService(
            PortfolioService portfolioService,
            OrderRepository orderRepository,
            StockSectorRepository sectorRepository,
            TradeMetricsCalculator metricsCalculator,
            RiskAndBehaviorCalculator riskCalculator,
            TodayMistakeAnalyzer todayMistakeAnalyzer
    ) {
        this.portfolioService = portfolioService;
        this.orderRepository = orderRepository;
        this.sectorRepository = sectorRepository;
        this.metricsCalculator = metricsCalculator;
        this.riskCalculator = riskCalculator;
        this.todayMistakeAnalyzer = todayMistakeAnalyzer;
    }

    public InsightsResponse getInsights(Long userId) {
        PortfolioResponse portfolio = portfolioService.getPortfolio(userId);
        List<Order> allOrders = orderRepository.findByUserIdOrderByCreatedAtAsc(userId);
        List<Order> closedTrades = allOrders.stream()
                .filter(o -> "SELL".equalsIgnoreCase(o.getSide()) && o.getRealizedPnl() != null)
                .toList();

        Map<String, BigDecimal> sectorAllocation = computeSectorAllocation(portfolio.holdings(), portfolio.holdingsValue());
        String topSector = "None";
        BigDecimal topSectorPct = BigDecimal.ZERO;
        for (Map.Entry<String, BigDecimal> e : sectorAllocation.entrySet()) {
            if (e.getValue().compareTo(topSectorPct) > 0) {
                topSector = e.getKey();
                topSectorPct = e.getValue();
            }
        }

        int riskIndex = riskCalculator.calculateRiskIndex(
                portfolio.holdings(), portfolio.netWorth(), portfolio.holdingsValue(), topSectorPct);
        String riskLabel = riskCalculator.classifyRisk(riskIndex, topSector);
        TodayReview todayReview = todayMistakeAnalyzer.analyze(allOrders, portfolio, topSector, topSectorPct);

        boolean enoughTrades = closedTrades.size() >= MIN_CLOSED_TRADES;
        if (!enoughTrades) {
            return new InsightsResponse(
                    false,
                    closedTrades.size(),
                    "Not enough trades yet",
                    BigDecimal.ZERO,
                    BigDecimal.ZERO,
                    riskIndex,
                    riskLabel,
                    0,
                    topSector,
                    topSectorPct,
                    sectorAllocation,
                    BigDecimal.ZERO,
                    BigDecimal.ZERO,
                    todayReview,
                    DISCLAIMER
            );
        }

        BigDecimal winRate = metricsCalculator.calculateWinRate(closedTrades);
        BigDecimal profitFactor = metricsCalculator.calculateProfitFactor(closedTrades);
        LossDiscipline lossDiscipline = computeLossDiscipline(closedTrades);
        int behaviorScore = riskCalculator.calculateBehaviorScore(
                winRate, profitFactor, riskIndex, lossDiscipline.speedPercent());

        return new InsightsResponse(
                true,
                closedTrades.size(),
                "Based on " + closedTrades.size() + " closed trades",
                winRate,
                profitFactor,
                riskIndex,
                riskLabel,
                behaviorScore,
                topSector,
                topSectorPct,
                sectorAllocation,
                lossDiscipline.speedPercent(),
                lossDiscipline.preservedCapital(),
                todayReview,
                DISCLAIMER
        );
    }

    private Map<String, BigDecimal> computeSectorAllocation(
            List<HoldingResponse> holdings,
            BigDecimal holdingsValue
    ) {
        Map<String, BigDecimal> rawTotals = new LinkedHashMap<>();
        if (holdings.isEmpty() || holdingsValue.compareTo(BigDecimal.ZERO) <= 0) {
            return rawTotals;
        }
        for (HoldingResponse h : holdings) {
            String sector = sectorRepository.findById(h.symbol())
                    .map(StockSectorMap::getSector)
                    .orElse(h.sector());
            rawTotals.merge(sector, h.marketValue(), BigDecimal::add);
        }
        Map<String, BigDecimal> percentages = new LinkedHashMap<>();
        for (Map.Entry<String, BigDecimal> e : rawTotals.entrySet()) {
            BigDecimal pct = e.getValue()
                    .multiply(BigDecimal.valueOf(100))
                    .divide(holdingsValue, 1, RoundingMode.HALF_UP);
            percentages.put(e.getKey(), pct);
        }
        return percentages;
    }

    private record LossDiscipline(BigDecimal speedPercent, BigDecimal preservedCapital) {}

    private LossDiscipline computeLossDiscipline(List<Order> closedTrades) {
        List<Order> losses = closedTrades.stream()
                .filter(o -> o.getRealizedPnl().compareTo(BigDecimal.ZERO) < 0)
                .toList();
        if (losses.size() < 2) {
            return new LossDiscipline(BigDecimal.ZERO, BigDecimal.ZERO);
        }
        int mid = losses.size() / 2;
        BigDecimal baselineAvgLoss = averageLossPct(losses.subList(0, mid));
        BigDecimal recentAvgLoss = averageLossPct(losses.subList(mid, losses.size()));
        if (baselineAvgLoss.compareTo(BigDecimal.ZERO) <= 0) {
            return new LossDiscipline(BigDecimal.ZERO, BigDecimal.ZERO);
        }
        BigDecimal improvementPct = baselineAvgLoss.subtract(recentAvgLoss)
                .multiply(BigDecimal.valueOf(100))
                .divide(baselineAvgLoss, 1, RoundingMode.HALF_UP);
        BigDecimal preserved = baselineAvgLoss.subtract(recentAvgLoss)
                .max(BigDecimal.ZERO)
                .multiply(losses.getLast().getGrossAmount())
                .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
        return new LossDiscipline(improvementPct, preserved);
    }

    private BigDecimal averageLossPct(List<Order> orders) {
        BigDecimal sum = BigDecimal.ZERO;
        for (Order o : orders) {
            if (o.getGrossAmount().compareTo(BigDecimal.ZERO) > 0) {
                BigDecimal pct = o.getRealizedPnl().abs()
                        .multiply(BigDecimal.valueOf(100))
                        .divide(o.getGrossAmount(), 4, RoundingMode.HALF_UP);
                sum = sum.add(pct);
            }
        }
        return sum.divide(BigDecimal.valueOf(orders.size()), 4, RoundingMode.HALF_UP);
    }
}
