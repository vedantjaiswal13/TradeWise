// Response DTO for user portfolio summary, holdings, and historical net worth; returned by PortfolioController.
package com.yourname.tradewise.model.dto.response;

import java.math.BigDecimal;
import java.util.List;

public record PortfolioResponse(
        BigDecimal cashBalance,
        BigDecimal initialCapital,
        BigDecimal holdingsValue,
        BigDecimal netWorth,
        BigDecimal totalPnl,
        BigDecimal totalPnlPercent,
        BigDecimal todayPnl,
        boolean marketOpen,
        List<HoldingResponse> holdings,
        List<SnapshotResponse> snapshots
) {
}
