// Integration tests for TradingService covering buy, sell, insufficient cash, short-sell rejection, market closed, and concurrent orders.
package com.yourname.tradewise.model.service;

import com.yourname.tradewise.cache.PriceCache;
import com.yourname.tradewise.cache.PriceCache.CachedQuote;
import com.yourname.tradewise.exception.MarketClosedException;
import com.yourname.tradewise.exception.NotEnoughCashException;
import com.yourname.tradewise.model.dto.request.OrderRequest;
import com.yourname.tradewise.model.dto.request.SignupRequest;
import com.yourname.tradewise.model.dto.response.AuthResponse;
import com.yourname.tradewise.model.dto.response.OrderResponse;
import com.yourname.tradewise.model.entity.Account;
import com.yourname.tradewise.model.entity.Holding;
import com.yourname.tradewise.model.repository.AccountRepository;
import com.yourname.tradewise.model.repository.HoldingRepository;
import com.yourname.tradewise.model.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

@SpringBootTest
@ActiveProfiles("test")
class TradingServiceTest {

    @Autowired private TradingService tradingService;
    @Autowired private AuthService authService;
    @Autowired private PriceCache priceCache;
    @Autowired private AccountRepository accountRepository;
    @Autowired private HoldingRepository holdingRepository;
    @Autowired private UserRepository userRepository;

    @MockitoBean private MarketHoursService marketHoursService;

    private Long userId;

    @BeforeEach
    void setUp() {
        userRepository.deleteAll();
        when(marketHoursService.isMarketOpen()).thenReturn(true);

        priceCache.putQuote(new CachedQuote(
                "RELIANCE",
                "NSE_EQ|INE002A01018",
                new BigDecimal("2500.0000"),
                new BigDecimal("2480.0000"),
                100000L,
                Instant.now(),
                true
        ));

        AuthResponse auth = authService.signup(new SignupRequest(
                "trader@example.com", "Password123!", "Prachi Trader"));
        this.userId = auth.user().id();
    }

    @Test
    void buyOrderDeductsCashAndCreatesHolding() {
        OrderResponse order = tradingService.placeOrder(userId, new OrderRequest("RELIANCE", "BUY", 10));

        assertEquals("FILLED", order.status());
        assertEquals(new BigDecimal("2500.0000"), order.fillPrice());
        assertEquals(new BigDecimal("25000.0000"), order.grossAmount());

        Account account = accountRepository.findByUserId(userId).orElseThrow();
        assertEquals(0, account.getCashBalance().compareTo(
                new BigDecimal("1000000.0000").subtract(order.netAmount())));

        Holding holding = holdingRepository.findByUserIdAndSymbol(userId, "RELIANCE").orElseThrow();
        assertEquals(10, holding.getQuantity());
        assertEquals(new BigDecimal("2500.0000"), holding.getAvgPrice());
    }

    @Test
    void sellOrderCreditsCashComputesPnlAndReducesHolding() {
        tradingService.placeOrder(userId, new OrderRequest("RELIANCE", "BUY", 10));

        priceCache.putQuote(new CachedQuote(
                "RELIANCE", "NSE_EQ|INE002A01018",
                new BigDecimal("2600.0000"), new BigDecimal("2480.0000"),
                120000L, Instant.now(), true
        ));

        OrderResponse sell = tradingService.placeOrder(userId, new OrderRequest("RELIANCE", "SELL", 4));
        assertNotNull(sell.realizedPnl());
        assertTrue(sell.realizedPnl().compareTo(BigDecimal.ZERO) > 0);

        Holding holding = holdingRepository.findByUserIdAndSymbol(userId, "RELIANCE").orElseThrow();
        assertEquals(6, holding.getQuantity());
    }

    @Test
    void buyFailsWhenNotEnoughCash() {
        assertThrows(NotEnoughCashException.class,
                () -> tradingService.placeOrder(userId, new OrderRequest("RELIANCE", "BUY", 500)));
    }

    @Test
    void sellFailsWhenShortSelling() {
        assertThrows(IllegalStateException.class,
                () -> tradingService.placeOrder(userId, new OrderRequest("RELIANCE", "SELL", 1)));
    }

    @Test
    void orderRejectedWhenMarketClosed() {
        when(marketHoursService.isMarketOpen()).thenReturn(false);
        assertThrows(MarketClosedException.class,
                () -> tradingService.placeOrder(userId, new OrderRequest("RELIANCE", "BUY", 1)));
    }

    @Test
    void concurrentBuyOrdersRespectRowLockAndNeverOverdrawCash() throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(2);
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);

        var task = (java.util.concurrent.Callable<Boolean>) () -> {
            ready.countDown();
            start.await();
            try {
                // 240 shares * 2500 = ₹6,00,000 (+ charges); only one can succeed on ₹10,00,000
                tradingService.placeOrder(userId, new OrderRequest("RELIANCE", "BUY", 240));
                return true;
            } catch (NotEnoughCashException ex) {
                return false;
            }
        };

        List<Future<Boolean>> futures = List.of(pool.submit(task), pool.submit(task));
        ready.await();
        start.countDown();

        int successes = 0;
        for (Future<Boolean> f : futures) {
            if (Boolean.TRUE.equals(f.get())) {
                successes++;
            }
        }
        pool.shutdown();

        assertEquals(1, successes);
        Account account = accountRepository.findByUserId(userId).orElseThrow();
        assertTrue(account.getCashBalance().compareTo(BigDecimal.ZERO) >= 0);
        Holding holding = holdingRepository.findByUserIdAndSymbol(userId, "RELIANCE").orElseThrow();
        assertEquals(240, holding.getQuantity());
    }
}
