// REST controller for order charge previews, order execution, and order history; delegates to TradingService.
package com.yourname.tradewise.controller;

import com.yourname.tradewise.model.dto.request.OrderRequest;
import com.yourname.tradewise.model.dto.response.ChargesResponse;
import com.yourname.tradewise.model.dto.response.OrderResponse;
import com.yourname.tradewise.model.service.TradingService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private final TradingService tradingService;

    public OrderController(TradingService tradingService) {
        this.tradingService = tradingService;
    }

    @PostMapping("/preview")
    public ChargesResponse preview(@Valid @RequestBody OrderRequest request) {
        return tradingService.previewCharges(request);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public OrderResponse placeOrder(Authentication authentication, @Valid @RequestBody OrderRequest request) {
        Long userId = (Long) authentication.getPrincipal();
        return tradingService.placeOrder(userId, request);
    }

    @GetMapping
    public List<OrderResponse> listOrders(Authentication authentication) {
        Long userId = (Long) authentication.getPrincipal();
        return tradingService.getOrders(userId);
    }
}
