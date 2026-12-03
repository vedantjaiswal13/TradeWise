// Response DTO for 20-day momentum vs equal-weight and Nifty 50 backtest; returned by BacktestController.
package com.yourname.tradewise.model.dto.response;

import java.math.BigDecimal;
import java.util.List;

public record BacktestResponse(
        String range,
        BigDecimal momentumReturnPercent,
        BigDecimal equalWeightReturnPercent,
        BigDecimal nifty50ReturnPercent,
        List<BacktestPoint> curve,
        String disclaimer
) {
    public record BacktestPoint(
            String date,
            BigDecimal momentum,
            BigDecimal equalWeight,
            BigDecimal nifty50
    ) {
    }
}
