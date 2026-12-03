// Request DTO for placing a delivery buy or sell order; validated by OrderController and executed by TradingService.
package com.yourname.tradewise.model.dto.request;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

public record OrderRequest(
        @NotBlank String symbol,
        @NotBlank @Pattern(regexp = "BUY|SELL", message = "side must be BUY or SELL") String side,
        @NotNull @Min(value = 1, message = "quantity must be at least 1 whole share") Integer quantity
) {
}
