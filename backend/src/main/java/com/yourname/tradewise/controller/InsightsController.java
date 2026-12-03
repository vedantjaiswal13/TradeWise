// REST controller for user behavioral trading insights; delegates to InsightsService.
package com.yourname.tradewise.controller;

import com.yourname.tradewise.model.dto.response.InsightsResponse;
import com.yourname.tradewise.model.service.InsightsService;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/insights")
public class InsightsController {

    private final InsightsService insightsService;

    public InsightsController(InsightsService insightsService) {
        this.insightsService = insightsService;
    }

    @GetMapping
    public InsightsResponse getInsights(Authentication authentication) {
        Long userId = (Long) authentication.getPrincipal();
        return insightsService.getInsights(userId);
    }
}
