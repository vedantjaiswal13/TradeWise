// Response DTO for executed orders; returned by OrderController and built from Order entity.
package com.yourname.tradewise.model.dto.response;

import com.yourname.tradewise.model.entity.Order;

import java.math.BigDecimal;
import java.time.Instant;

public record OrderResponse(
        Long id,
        String symbol,
        String side,
        Integer quantity,
        BigDecimal fillPrice,
        BigDecimal grossAmount,
        BigDecimal brokerage,
        BigDecimal stt,
        BigDecimal exchangeCharges,
        BigDecimal gst,
        BigDecimal totalCharges,
        BigDecimal netAmount,
        BigDecimal realizedPnl,
        String status,
        Instant createdAt
) {
    public static OrderResponse from(Order order) {
        return new OrderResponse(
                order.getId(),
                order.getSymbol(),
                order.getSide(),
                order.getQuantity(),
                order.getFillPrice(),
                order.getGrossAmount(),
                order.getBrokerage(),
                order.getStt(),
                order.getExchangeCharges(),
                order.getGst(),
                order.getTotalCharges(),
                order.getNetAmount(),
                order.getRealizedPnl(),
                order.getStatus(),
                order.getCreatedAt()
        );
    }
}
