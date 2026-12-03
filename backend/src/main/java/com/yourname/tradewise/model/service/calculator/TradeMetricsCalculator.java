// Computes win rate and profit factor from closed SELL orders using BigDecimal; called by InsightsService.
package com.yourname.tradewise.model.service.calculator;

import com.yourname.tradewise.model.entity.Order;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

@Component
public class TradeMetricsCalculator {

    public BigDecimal calculateWinRate(List<Order> closedOrders) {
        if (closedOrders.isEmpty()) {
            return BigDecimal.ZERO;
        }
        long wins = closedOrders.stream()
                .filter(o -> o.getRealizedPnl() != null && o.getRealizedPnl().compareTo(BigDecimal.ZERO) > 0)
                .count();
        return BigDecimal.valueOf(wins * 100.0)
                .divide(BigDecimal.valueOf(closedOrders.size()), 1, RoundingMode.HALF_UP);
    }

    public BigDecimal calculateProfitFactor(List<Order> closedOrders) {
        BigDecimal grossProfit = BigDecimal.ZERO;
        BigDecimal grossLoss = BigDecimal.ZERO;
        for (Order o : closedOrders) {
            if (o.getRealizedPnl() == null) {
                continue;
            }
            if (o.getRealizedPnl().compareTo(BigDecimal.ZERO) > 0) {
                grossProfit = grossProfit.add(o.getRealizedPnl());
            } else if (o.getRealizedPnl().compareTo(BigDecimal.ZERO) < 0) {
                grossLoss = grossLoss.add(o.getRealizedPnl().abs());
            }
        }
        if (grossLoss.compareTo(BigDecimal.ZERO) == 0) {
            return grossProfit.compareTo(BigDecimal.ZERO) > 0
                    ? new BigDecimal("9.99")
                    : BigDecimal.ZERO;
        }
        return grossProfit.divide(grossLoss, 2, RoundingMode.HALF_UP);
    }
}
