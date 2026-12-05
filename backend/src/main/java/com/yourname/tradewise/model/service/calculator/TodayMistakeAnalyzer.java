// Analyzes today's IST orders and holdings against real trading rules to detect mistakes and improvements; called by InsightsService.
package com.yourname.tradewise.model.service.calculator;

import com.yourname.tradewise.model.dto.response.HoldingResponse;
import com.yourname.tradewise.model.dto.response.InsightsResponse.MistakeItem;
import com.yourname.tradewise.model.dto.response.InsightsResponse.TodayReview;
import com.yourname.tradewise.model.dto.response.PortfolioResponse;
import com.yourname.tradewise.model.entity.Order;
import com.yourname.tradewise.model.service.MarketHoursService;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@Component
public class TodayMistakeAnalyzer {

    private static final LocalTime OPEN_START = LocalTime.of(9, 15);
    private static final LocalTime OPEN_END = LocalTime.of(9, 30);

    public TodayReview analyze(
            List<Order> allOrders,
            PortfolioResponse portfolio,
            String topSector,
            BigDecimal topSectorPct
    ) {
        LocalDate todayIst = LocalDate.now(MarketHoursService.IST);
        return analyzeForDate(allOrders, portfolio, topSector, topSectorPct, todayIst);
    }

    public TodayReview analyzeForDate(
            List<Order> allOrders,
            PortfolioResponse portfolio,
            String topSector,
            BigDecimal topSectorPct,
            LocalDate targetDateIst
    ) {
        List<Order> todayOrders = allOrders.stream()
                .filter(o -> o.getCreatedAt() != null
                        && o.getCreatedAt().atZone(MarketHoursService.IST).toLocalDate().equals(targetDateIst))
                .toList();

        if (todayOrders.isEmpty()) {
            return new TodayReview(
                    0,
                    "No trades placed today yet.",
                    List.of(),
                    List.of("Stick to your watchlist and wait for high-conviction setups.")
            );
        }

        List<MistakeItem> mistakes = new ArrayList<>();
        Set<String> improvements = new LinkedHashSet<>();

        checkPositionSizing(todayOrders, portfolio, topSector, topSectorPct, mistakes, improvements);
        checkRevengeTrading(todayOrders, mistakes, improvements);
        checkAveragingDown(todayOrders, portfolio.holdings(), mistakes, improvements);
        checkFomoChasing(todayOrders, portfolio.holdings(), mistakes, improvements);
        checkOvertradingAndFeeDrag(todayOrders, mistakes, improvements);
        checkDispositionEffect(todayOrders, portfolio.holdings(), mistakes, improvements);
        checkOpeningVolatility(todayOrders, mistakes, improvements);

        String summary = mistakes.isEmpty()
                ? "Clean execution today — no trading rule violations detected."
                : mistakes.size() + " trading mistake" + (mistakes.size() > 1 ? "s" : "") + " detected today.";

        if (improvements.isEmpty()) {
            improvements.add("Keep following your position sizing and stop-loss discipline.");
        }

        return new TodayReview(todayOrders.size(), summary, mistakes, List.copyOf(improvements));
    }

    private void checkPositionSizing(
            List<Order> todayOrders,
            PortfolioResponse portfolio,
            String topSector,
            BigDecimal topSectorPct,
            List<MistakeItem> mistakes,
            Set<String> improvements
    ) {
        BigDecimal netWorth = portfolio.netWorth();
        if (netWorth.compareTo(BigDecimal.ZERO) <= 0) return;

        for (Order o : todayOrders) {
            if ("BUY".equalsIgnoreCase(o.getSide())) {
                BigDecimal pct = o.getGrossAmount().multiply(BigDecimal.valueOf(100))
                        .divide(netWorth, 1, RoundingMode.HALF_UP);
                if (pct.compareTo(new BigDecimal("20")) > 0) {
                    mistakes.add(new MistakeItem(
                            "Oversized Position",
                            "HIGH",
                            "Bought " + o.getSymbol() + " worth " + pct + "% of net worth in one trade."
                    ));
                    improvements.add("Cap any single stock allocation at ≤ 15% of capital.");
                    break;
                }
            }
        }
        if (topSectorPct.compareTo(new BigDecimal("40")) > 0) {
            mistakes.add(new MistakeItem(
                    "Sector Over-Concentration",
                    "MEDIUM",
                    topSectorPct.setScale(0, RoundingMode.HALF_UP) + "% of equity is concentrated in " + topSector + "."
            ));
            improvements.add("Diversify across sectors so no single sector exceeds 35% of equity.");
        }
    }

    private void checkRevengeTrading(
            List<Order> todayOrders,
            List<MistakeItem> mistakes,
            Set<String> improvements
    ) {
        Order lastLossSell = null;
        for (Order o : todayOrders) {
            if ("SELL".equalsIgnoreCase(o.getSide()) && o.getRealizedPnl() != null
                    && o.getRealizedPnl().compareTo(BigDecimal.ZERO) < 0) {
                lastLossSell = o;
            } else if ("BUY".equalsIgnoreCase(o.getSide()) && lastLossSell != null) {
                long mins = Duration.between(lastLossSell.getCreatedAt(), o.getCreatedAt()).toMinutes();
                if (mins >= 0 && mins <= 30) {
                    mistakes.add(new MistakeItem(
                            "Revenge Trading",
                            "HIGH",
                            "Bought " + o.getSymbol() + " just " + mins + "m after booking a loss on " + lastLossSell.getSymbol() + "."
                    ));
                    improvements.add("Take a 30-minute cooldown after any losing trade before re-entering.");
                    return;
                }
            }
        }
    }

    private void checkAveragingDown(
            List<Order> todayOrders,
            List<HoldingResponse> holdings,
            List<MistakeItem> mistakes,
            Set<String> improvements
    ) {
        for (Order o : todayOrders) {
            if (!"BUY".equalsIgnoreCase(o.getSide())) continue;
            for (HoldingResponse h : holdings) {
                if (h.symbol().equalsIgnoreCase(o.getSymbol())
                        && h.unrealizedPnlPercent().compareTo(new BigDecimal("-3")) < 0) {
                    mistakes.add(new MistakeItem(
                            "Averaging Down on Loser",
                            "MEDIUM",
                            "Added " + o.getSymbol() + " while position is down " + h.unrealizedPnlPercent() + "%."
                    ));
                    improvements.add("Respect a 2–3% stop-loss instead of adding to losing positions.");
                    return;
                }
            }
        }
    }

    private void checkFomoChasing(
            List<Order> todayOrders,
            List<HoldingResponse> holdings,
            List<MistakeItem> mistakes,
            Set<String> improvements
    ) {
        for (Order o : todayOrders) {
            if (!"BUY".equalsIgnoreCase(o.getSide())) continue;
            for (HoldingResponse h : holdings) {
                if (h.symbol().equalsIgnoreCase(o.getSymbol())
                        && h.dayChangePercent().compareTo(new BigDecimal("3.5")) > 0) {
                    mistakes.add(new MistakeItem(
                            "Chasing Extended Move (FOMO)",
                            "MEDIUM",
                            "Bought " + o.getSymbol() + " while up +" + h.dayChangePercent() + "% on the day."
                    ));
                    improvements.add("Avoid chasing stocks extended > 3% intraday; wait for pullbacks.");
                    return;
                }
            }
        }
    }

    private void checkOvertradingAndFeeDrag(
            List<Order> todayOrders,
            List<MistakeItem> mistakes,
            Set<String> improvements
    ) {
        if (todayOrders.size() > 6) {
            mistakes.add(new MistakeItem(
                    "Overtrading",
                    "MEDIUM",
                    "Placed " + todayOrders.size() + " orders today, increasing slippage and charges."
            ));
            improvements.add("Limit daily trades to high-conviction setups (≤ 5 orders/day).");
        }
        BigDecimal totalCharges = BigDecimal.ZERO;
        BigDecimal grossProfit = BigDecimal.ZERO;
        for (Order o : todayOrders) {
            if (o.getTotalCharges() != null) totalCharges = totalCharges.add(o.getTotalCharges());
            if (o.getRealizedPnl() != null && o.getRealizedPnl().compareTo(BigDecimal.ZERO) > 0) {
                grossProfit = grossProfit.add(o.getRealizedPnl());
            }
        }
        if (grossProfit.compareTo(BigDecimal.ZERO) > 0) {
            BigDecimal feeRatio = totalCharges.multiply(BigDecimal.valueOf(100))
                    .divide(grossProfit, 0, RoundingMode.HALF_UP);
            if (feeRatio.compareTo(new BigDecimal("25")) > 0) {
                mistakes.add(new MistakeItem(
                        "High Fee Drag",
                        "MEDIUM",
                        "Estimated charges ate " + feeRatio + "% of today's realized profit."
                ));
                improvements.add("Target larger reward-to-risk moves so charges stay under 10% of profits.");
            }
        }
    }

    private void checkDispositionEffect(
            List<Order> todayOrders,
            List<HoldingResponse> holdings,
            List<MistakeItem> mistakes,
            Set<String> improvements
    ) {
        boolean cutWinnerEarly = todayOrders.stream().anyMatch(o ->
                "SELL".equalsIgnoreCase(o.getSide())
                        && o.getRealizedPnl() != null
                        && o.getRealizedPnl().compareTo(BigDecimal.ZERO) > 0
                        && o.getGrossAmount().compareTo(BigDecimal.ZERO) > 0
                        && o.getRealizedPnl().multiply(BigDecimal.valueOf(100))
                                .divide(o.getGrossAmount(), 2, RoundingMode.HALF_UP)
                                .compareTo(BigDecimal.ONE) < 0);

        boolean holdingDeepLoser = holdings.stream()
                .anyMatch(h -> h.unrealizedPnlPercent().compareTo(new BigDecimal("-4")) < 0);

        if (cutWinnerEarly && holdingDeepLoser) {
            mistakes.add(new MistakeItem(
                    "Cutting Winners Early",
                    "MEDIUM",
                    "Booked a <1% win today while still holding a position down >4%."
            ));
            improvements.add("Let winners run with trailing stops and cut losing trades earlier.");
        }
    }

    private void checkOpeningVolatility(
            List<Order> todayOrders,
            List<MistakeItem> mistakes,
            Set<String> improvements
    ) {
        for (Order o : todayOrders) {
            if (!"BUY".equalsIgnoreCase(o.getSide())) continue;
            ZonedDateTime ist = o.getCreatedAt().atZone(MarketHoursService.IST);
            LocalTime t = ist.toLocalTime();
            if (!t.isBefore(OPEN_START) && t.isBefore(OPEN_END)) {
                mistakes.add(new MistakeItem(
                        "Opening-Bell Volatility Entry",
                        "LOW",
                        "Entered " + o.getSymbol() + " at " + t.toString().substring(0, 5) + " IST during opening whipsaws."
                ));
                improvements.add("Wait until 09:30 IST for opening volatility to settle before buying.");
                return;
            }
        }
    }
}
