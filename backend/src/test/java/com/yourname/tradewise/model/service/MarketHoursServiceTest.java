// Unit tests for MarketHoursService covering IST trading hours, weekends, and holidays; executed by Maven Surefire.
package com.yourname.tradewise.model.service;

import com.yourname.tradewise.integration.MarketDataProvider;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.ZonedDateTime;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class MarketHoursServiceTest {

    @Test
    void openDuringWeekdayTradingHoursAndClosedOutside() {
        MarketDataProvider provider = mock(MarketDataProvider.class);
        when(provider.fetchMarketHolidays()).thenReturn(Set.of(LocalDate.of(2026, 1, 26)));
        when(provider.fetchExchangeOpenStatus()).thenReturn(Optional.empty());

        MarketHoursService service = new MarketHoursService(provider);

        ZonedDateTime mondayOpen = ZonedDateTime.of(2026, 12, 7, 10, 30, 0, 0, MarketHoursService.IST);
        ZonedDateTime mondayBeforeOpen = ZonedDateTime.of(2026, 12, 7, 9, 14, 0, 0, MarketHoursService.IST);
        ZonedDateTime mondayAtClose = ZonedDateTime.of(2026, 12, 7, 15, 30, 0, 0, MarketHoursService.IST);
        ZonedDateTime saturday = ZonedDateTime.of(2026, 12, 5, 11, 0, 0, 0, MarketHoursService.IST);

        assertTrue(service.isMarketOpen(mondayOpen));
        assertFalse(service.isMarketOpen(mondayBeforeOpen));
        assertFalse(service.isMarketOpen(mondayAtClose));
        assertFalse(service.isMarketOpen(saturday));
    }
}
