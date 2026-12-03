// REST controller for user portfolio summary and holdings; delegates to PortfolioService.
package com.yourname.tradewise.controller;

import com.yourname.tradewise.model.dto.response.PortfolioResponse;
import com.yourname.tradewise.model.service.PortfolioService;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/portfolio")
public class PortfolioController {

    private final PortfolioService portfolioService;

    public PortfolioController(PortfolioService portfolioService) {
        this.portfolioService = portfolioService;
    }

    @GetMapping
    public PortfolioResponse getPortfolio(Authentication authentication) {
        Long userId = (Long) authentication.getPrincipal();
        return portfolioService.getPortfolio(userId);
    }
}
