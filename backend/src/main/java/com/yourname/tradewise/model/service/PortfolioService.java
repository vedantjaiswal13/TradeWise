// Aggregates user cash balance, live-valued holdings, and net worth snapshots; called by PortfolioController and SnapshotJob.
package com.yourname.tradewise.model.service;

import com.yourname.tradewise.model.dto.response.HoldingResponse;
import com.yourname.tradewise.model.dto.response.PortfolioResponse;
import com.yourname.tradewise.model.dto.response.QuoteResponse;
import com.yourname.tradewise.model.dto.response.SnapshotResponse;
import com.yourname.tradewise.model.entity.Account;
import com.yourname.tradewise.model.entity.Holding;
import com.yourname.tradewise.model.repository.AccountRepository;
import com.yourname.tradewise.model.repository.HoldingRepository;
import com.yourname.tradewise.model.repository.PortfolioSnapshotRepository;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

@Service
public class PortfolioService {

    private final AccountRepository accountRepository;
    private final HoldingRepository holdingRepository;
    private final PortfolioSnapshotRepository snapshotRepository;
    private final StockService stockService;
    private final MarketHoursService marketHoursService;

    public PortfolioService(
            AccountRepository accountRepository,
            HoldingRepository holdingRepository,
            PortfolioSnapshotRepository snapshotRepository,
            StockService stockService,
            MarketHoursService marketHoursService
    ) {
        this.accountRepository = accountRepository;
        this.holdingRepository = holdingRepository;
        this.snapshotRepository = snapshotRepository;
        this.stockService = stockService;
        this.marketHoursService = marketHoursService;
    }

    public PortfolioResponse getPortfolio(Long userId) {
        Account account = accountRepository.findByUserId(userId)
                .orElseThrow(() -> new IllegalArgumentException("Trading account not found"));
        List<Holding> holdings = holdingRepository.findByUserIdOrderBySymbolAsc(userId);

        BigDecimal holdingsValue = BigDecimal.ZERO;
        BigDecimal todayPnl = BigDecimal.ZERO;
        List<HoldingResponse> holdingResponses = new ArrayList<>();

        for (Holding h : holdings) {
            QuoteResponse quote = safeQuote(h.getSymbol());
            BigDecimal currentPrice = quote != null ? quote.lastPrice() : h.getAvgPrice();
            boolean stale = quote == null || quote.stale();
            BigDecimal qty = BigDecimal.valueOf(h.getQuantity());

            BigDecimal marketValue = currentPrice.multiply(qty).setScale(4, RoundingMode.HALF_UP);
            BigDecimal costBasis = h.getAvgPrice().multiply(qty);
            BigDecimal unrealizedPnl = marketValue.subtract(costBasis).setScale(4, RoundingMode.HALF_UP);
            BigDecimal unrealizedPct = costBasis.compareTo(BigDecimal.ZERO) > 0
                    ? unrealizedPnl.multiply(BigDecimal.valueOf(100)).divide(costBasis, 2, RoundingMode.HALF_UP)
                    : BigDecimal.ZERO;

            BigDecimal dayChangePct = quote != null ? quote.changePercent() : BigDecimal.ZERO;
            if (quote != null) {
                todayPnl = todayPnl.add(quote.change().multiply(qty));
            }
            holdingsValue = holdingsValue.add(marketValue);

            holdingResponses.add(new HoldingResponse(
                    h.getSymbol(),
                    quote != null ? quote.companyName() : h.getSymbol(),
                    quote != null ? quote.sector() : "Equity",
                    h.getQuantity(),
                    h.getAvgPrice(),
                    currentPrice,
                    marketValue,
                    unrealizedPnl,
                    unrealizedPct,
                    dayChangePct,
                    stale
            ));
        }

        BigDecimal netWorth = account.getCashBalance().add(holdingsValue).setScale(4, RoundingMode.HALF_UP);
        BigDecimal totalPnl = netWorth.subtract(account.getInitialCapital()).setScale(4, RoundingMode.HALF_UP);
        BigDecimal totalPnlPct = account.getInitialCapital().compareTo(BigDecimal.ZERO) > 0
                ? totalPnl.multiply(BigDecimal.valueOf(100))
                        .divide(account.getInitialCapital(), 2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO;

        List<SnapshotResponse> snapshots = snapshotRepository.findByUserIdOrderBySnapshotDateAsc(userId).stream()
                .map(s -> new SnapshotResponse(s.getSnapshotDate(), s.getNetWorth(), s.getCashBalance(), s.getHoldingsValue()))
                .toList();

        return new PortfolioResponse(
                account.getCashBalance(),
                account.getInitialCapital(),
                holdingsValue.setScale(4, RoundingMode.HALF_UP),
                netWorth,
                totalPnl,
                totalPnlPct,
                todayPnl.setScale(4, RoundingMode.HALF_UP),
                marketHoursService.isMarketOpen(),
                holdingResponses,
                snapshots
        );
    }

    private QuoteResponse safeQuote(String symbol) {
        try {
            return stockService.getQuote(symbol);
        } catch (Exception ex) {
            return null;
        }
    }
}
