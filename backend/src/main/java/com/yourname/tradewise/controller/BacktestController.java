// REST controller for 20-day momentum vs equal-weight and Nifty 50 backtest; delegates to BacktestService.
package com.yourname.tradewise.controller;

import com.yourname.tradewise.model.dto.response.BacktestResponse;
import com.yourname.tradewise.model.service.BacktestService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/backtest")
public class BacktestController {

    private final BacktestService backtestService;

    public BacktestController(BacktestService backtestService) {
        this.backtestService = backtestService;
    }

    @GetMapping
    public BacktestResponse run(@RequestParam(name = "range", defaultValue = "6M") String range) {
        return backtestService.runMomentumBacktest(range);
    }
}
