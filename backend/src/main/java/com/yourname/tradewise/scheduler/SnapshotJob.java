// Daily scheduled job at 15:45 IST on trading days that saves each user's net worth snapshot; executed by Spring Scheduler.
package com.yourname.tradewise.scheduler;

import com.yourname.tradewise.model.dto.response.PortfolioResponse;
import com.yourname.tradewise.model.entity.Account;
import com.yourname.tradewise.model.entity.PortfolioSnapshot;
import com.yourname.tradewise.model.repository.AccountRepository;
import com.yourname.tradewise.model.repository.PortfolioSnapshotRepository;
import com.yourname.tradewise.model.service.MarketHoursService;
import com.yourname.tradewise.model.service.PortfolioService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

@Component
public class SnapshotJob {

    private static final Logger log = LoggerFactory.getLogger(SnapshotJob.class);

    private final AccountRepository accountRepository;
    private final PortfolioSnapshotRepository snapshotRepository;
    private final PortfolioService portfolioService;
    private final MarketHoursService marketHoursService;

    public SnapshotJob(
            AccountRepository accountRepository,
            PortfolioSnapshotRepository snapshotRepository,
            PortfolioService portfolioService,
            MarketHoursService marketHoursService
    ) {
        this.accountRepository = accountRepository;
        this.snapshotRepository = snapshotRepository;
        this.portfolioService = portfolioService;
        this.marketHoursService = marketHoursService;
    }

    @Scheduled(cron = "0 45 15 * * MON-FRI", zone = "Asia/Kolkata")
    @Transactional
    public void saveDailySnapshots() {
        LocalDate today = LocalDate.now(MarketHoursService.IST);
        if (!marketHoursService.isTradingDay(today)) {
            return;
        }
        int saved = 0;
        for (Account account : accountRepository.findAll()) {
            PortfolioResponse portfolio = portfolioService.getPortfolio(account.getUserId());
            PortfolioSnapshot snapshot = snapshotRepository
                    .findByUserIdAndSnapshotDate(account.getUserId(), today)
                    .orElseGet(PortfolioSnapshot::new);
            snapshot.setUserId(account.getUserId());
            snapshot.setSnapshotDate(today);
            snapshot.setCashBalance(portfolio.cashBalance());
            snapshot.setHoldingsValue(portfolio.holdingsValue());
            snapshot.setNetWorth(portfolio.netWorth());
            snapshotRepository.save(snapshot);
            saved++;
        }
        log.info("Saved {} daily portfolio snapshots for {}", saved, today);
    }
}
