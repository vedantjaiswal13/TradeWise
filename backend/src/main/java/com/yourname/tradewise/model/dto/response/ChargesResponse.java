// Response DTO for simulated order charges breakdown (marked estimated); returned by OrderController preview and OrderResponse.
package com.yourname.tradewise.model.dto.response;

import java.math.BigDecimal;

public record ChargesResponse(
        BigDecimal grossAmount,
        BigDecimal brokerage,
        BigDecimal stt,
        BigDecimal exchangeCharges,
        BigDecimal gst,
        BigDecimal totalCharges,
        BigDecimal netAmount,
        boolean estimated
) {
}
