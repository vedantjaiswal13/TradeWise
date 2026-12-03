// Configuration properties for paper trading capital, simulated charges, and market hours enforcement; read by TradingService and ChargesCalculator.
package com.yourname.tradewise.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.math.BigDecimal;

@ConfigurationProperties(prefix = "tradewise.trading")
public record TradingProperties(
        BigDecimal initialCapital,
        BigDecimal brokerageRate,
        BigDecimal brokerageMax,
        BigDecimal sttRate,
        BigDecimal exchangeChargeRate,
        BigDecimal gstRate,
        boolean enforceMarketHours
) {
}
