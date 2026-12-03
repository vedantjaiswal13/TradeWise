// Determines NSE equity market hours (9:15-15:30 IST, Mon-Fri) with cached Upstox holiday & status checks; called by TradingService and StockService.
package com.yourname.tradewise.model.service;

import com.yourname.tradewise.integration.MarketDataProvider;
import com.yourname.tradewise.model.dto.response.MarketStatusResponse;
import org.springframework.stereotype.Service;

import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.Optional;
import java.util.Set;

@Service
public class MarketHoursService {

    public static final ZoneId IST = ZoneId.of("Asia/Kolkata");
    private static final LocalTime MARKET_OPEN = LocalTime.of(9, 15);
    private static final LocalTime MARKET_CLOSE = LocalTime.of(15, 30);

    private final MarketDataProvider marketDataProvider;

    private volatile Set<LocalDate> cachedHolidays = Set.of();
    private volatile LocalDate holidaysFetchedDate = null;
    private volatile Boolean cachedExchangeOpen = null;
    private volatile Instant exchangeStatusFetchedAt = null;

    public MarketHoursService(MarketDataProvider marketDataProvider) {
        this.marketDataProvider = marketDataProvider;
    }

    public boolean isMarketOpen() {
        return isMarketOpen(ZonedDateTime.now(IST));
    }

    public boolean isMarketOpen(ZonedDateTime istNow) {
        LocalDate today = istNow.toLocalDate();
        if (isWeekend(today) || isHoliday(today)) {
            return false;
        }
        LocalTime time = istNow.toLocalTime();
        if (time.isBefore(MARKET_OPEN) || !time.isBefore(MARKET_CLOSE)) {
            return false;
        }
        Optional<Boolean> exchangeOpen = getCachedExchangeStatus();
        return exchangeOpen.orElse(true);
    }

    public MarketStatusResponse getMarketStatus() {
        boolean open = isMarketOpen();
        if (open) {
            return new MarketStatusResponse(true, "NSE Open", "MARKET OPEN", "Live quote");
        }
        return new MarketStatusResponse(false, "Market Closed", "Market Closed", "Last close");
    }

    public boolean isTradingDay(LocalDate date) {
        return !isWeekend(date) && !isHoliday(date);
    }

    private boolean isWeekend(LocalDate date) {
        DayOfWeek dow = date.getDayOfWeek();
        return dow == DayOfWeek.SATURDAY || dow == DayOfWeek.SUNDAY;
    }

    private boolean isHoliday(LocalDate date) {
        LocalDate today = LocalDate.now(IST);
        if (!today.equals(holidaysFetchedDate)) {
            Set<LocalDate> fetched = marketDataProvider.fetchMarketHolidays();
            if (!fetched.isEmpty()) {
                cachedHolidays = fetched;
            }
            holidaysFetchedDate = today;
        }
        return cachedHolidays.contains(date);
    }

    private Optional<Boolean> getCachedExchangeStatus() {
        Instant now = Instant.now();
        if (exchangeStatusFetchedAt == null || exchangeStatusFetchedAt.plusSeconds(300).isBefore(now)) {
            Optional<Boolean> status = marketDataProvider.fetchExchangeOpenStatus();
            status.ifPresent(s -> cachedExchangeOpen = s);
            exchangeStatusFetchedAt = now;
        }
        return Optional.ofNullable(cachedExchangeOpen);
    }
}
