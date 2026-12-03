// Response DTO for OHLCV chart candle points; returned by StockController for 1D/1W/1M/6M/1Y/ALL charts.
package com.yourname.tradewise.model.dto.response;

import java.math.BigDecimal;

public record CandleResponse(
        String timestamp,
        BigDecimal open,
        BigDecimal high,
        BigDecimal low,
        BigDecimal close,
        long volume
) {
}
