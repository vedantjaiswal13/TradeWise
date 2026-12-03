// Executes delivery-only paper buy/sell orders in one locked DB transaction; called by OrderController.
package com.yourname.tradewise.model.service;

import com.yourname.tradewise.config.TradingProperties;
import com.yourname.tradewise.exception.MarketClosedException;
import com.yourname.tradewise.exception.NotEnoughCashException;
import com.yourname.tradewise.model.dto.request.OrderRequest;
import com.yourname.tradewise.model.dto.response.ChargesResponse;
import com.yourname.tradewise.model.dto.response.OrderResponse;
import com.yourname.tradewise.model.dto.response.QuoteResponse;
import com.yourname.tradewise.model.entity.Account;
import com.yourname.tradewise.model.entity.Holding;
import com.yourname.tradewise.model.entity.Order;
import com.yourname.tradewise.model.repository.AccountRepository;
import com.yourname.tradewise.model.repository.HoldingRepository;
import com.yourname.tradewise.model.repository.OrderRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

@Service
public class TradingService {

    private final AccountRepository accountRepository;
    private final HoldingRepository holdingRepository;
    private final OrderRepository orderRepository;
    private final StockService stockService;
    private final MarketHoursService marketHoursService;
    private final ChargesCalculator chargesCalculator;
    private final TradingProperties tradingProperties;

    public TradingService(
            AccountRepository accountRepository,
            HoldingRepository holdingRepository,
            OrderRepository orderRepository,
            StockService stockService,
            MarketHoursService marketHoursService,
            ChargesCalculator chargesCalculator,
            TradingProperties tradingProperties
    ) {
        this.accountRepository = accountRepository;
        this.holdingRepository = holdingRepository;
        this.orderRepository = orderRepository;
        this.stockService = stockService;
        this.marketHoursService = marketHoursService;
        this.chargesCalculator = chargesCalculator;
        this.tradingProperties = tradingProperties;
    }

    public ChargesResponse previewCharges(OrderRequest request) {
        QuoteResponse quote = stockService.getQuote(request.symbol());
        return chargesCalculator.calculate(request.side(), request.quantity(), quote.lastPrice());
    }

    @Transactional
    public OrderResponse placeOrder(Long userId, OrderRequest request) {
        if (tradingProperties.enforceMarketHours() && !marketHoursService.isMarketOpen()) {
            throw new MarketClosedException("NSE is currently closed. Orders can only be placed between 09:15 and 15:30 IST on trading days.");
        }

        String symbol = request.symbol().trim().toUpperCase();
        String side = request.side().trim().toUpperCase();
        int quantity = request.quantity();
        if (quantity <= 0) {
            throw new IllegalArgumentException("Quantity must be at least 1 whole share");
        }

        QuoteResponse quote = stockService.getQuote(symbol);
        BigDecimal fillPrice = quote.lastPrice();
        if (fillPrice == null || fillPrice.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalStateException("Invalid market price for " + symbol);
        }

        Account account = accountRepository.findByUserIdForUpdate(userId)
                .orElseThrow(() -> new IllegalArgumentException("Trading account not found"));

        ChargesResponse charges = chargesCalculator.calculate(side, quantity, fillPrice);
        BigDecimal realizedPnl = null;

        if ("BUY".equals(side)) {
            executeBuy(account, symbol, quote.instrumentKey(), quantity, fillPrice, charges.netAmount());
        } else if ("SELL".equals(side)) {
            realizedPnl = executeSell(account, symbol, quantity, fillPrice, charges);
        } else {
            throw new IllegalArgumentException("Order side must be BUY or SELL");
        }

        Order order = buildOrder(userId, symbol, quote.instrumentKey(), side, quantity, fillPrice, charges, realizedPnl);
        return OrderResponse.from(orderRepository.save(order));
    }

    public List<OrderResponse> getOrders(Long userId) {
        return orderRepository.findByUserIdOrderByCreatedAtDesc(userId).stream()
                .map(OrderResponse::from)
                .toList();
    }

    private void executeBuy(
            Account account,
            String symbol,
            String instrumentKey,
            int quantity,
            BigDecimal fillPrice,
            BigDecimal netDebit
    ) {
        if (account.getCashBalance().compareTo(netDebit) < 0) {
            throw new NotEnoughCashException("Insufficient virtual cash. Required ₹"
                    + netDebit.setScale(2, RoundingMode.HALF_UP)
                    + ", available ₹" + account.getCashBalance().setScale(2, RoundingMode.HALF_UP));
        }
        account.setCashBalance(account.getCashBalance().subtract(netDebit).setScale(4, RoundingMode.HALF_UP));
        accountRepository.save(account);

        Holding holding = holdingRepository.findByUserIdAndSymbol(account.getUserId(), symbol).orElse(null);
        if (holding == null) {
            holding = new Holding();
            holding.setUserId(account.getUserId());
            holding.setSymbol(symbol);
            holding.setInstrumentKey(instrumentKey);
            holding.setQuantity(quantity);
            holding.setAvgPrice(fillPrice.setScale(4, RoundingMode.HALF_UP));
        } else {
            int totalQty = holding.getQuantity() + quantity;
            BigDecimal existingCost = holding.getAvgPrice().multiply(BigDecimal.valueOf(holding.getQuantity()));
            BigDecimal addedCost = fillPrice.multiply(BigDecimal.valueOf(quantity));
            BigDecimal newAvg = existingCost.add(addedCost)
                    .divide(BigDecimal.valueOf(totalQty), 4, RoundingMode.HALF_UP);
            holding.setQuantity(totalQty);
            holding.setAvgPrice(newAvg);
        }
        holdingRepository.save(holding);
    }

    private BigDecimal executeSell(
            Account account,
            String symbol,
            int quantity,
            BigDecimal fillPrice,
            ChargesResponse charges
    ) {
        Holding holding = holdingRepository.findByUserIdAndSymbol(account.getUserId(), symbol)
                .orElseThrow(() -> new IllegalStateException("No holding found for " + symbol + ". Short selling is not allowed."));
        if (holding.getQuantity() < quantity) {
            throw new IllegalStateException("Insufficient shares of " + symbol
                    + ". Owned: " + holding.getQuantity() + ", requested: " + quantity);
        }

        BigDecimal costBasis = holding.getAvgPrice().multiply(BigDecimal.valueOf(quantity));
        BigDecimal proceeds = charges.netAmount();
        BigDecimal realizedPnl = proceeds.subtract(costBasis).setScale(4, RoundingMode.HALF_UP);

        account.setCashBalance(account.getCashBalance().add(proceeds).setScale(4, RoundingMode.HALF_UP));
        accountRepository.save(account);

        int remaining = holding.getQuantity() - quantity;
        if (remaining == 0) {
            holdingRepository.delete(holding);
        } else {
            holding.setQuantity(remaining);
            holdingRepository.save(holding);
        }
        return realizedPnl;
    }

    private Order buildOrder(
            Long userId,
            String symbol,
            String instrumentKey,
            String side,
            int quantity,
            BigDecimal fillPrice,
            ChargesResponse charges,
            BigDecimal realizedPnl
    ) {
        Order order = new Order();
        order.setUserId(userId);
        order.setSymbol(symbol);
        order.setInstrumentKey(instrumentKey);
        order.setSide(side);
        order.setQuantity(quantity);
        order.setFillPrice(fillPrice.setScale(4, RoundingMode.HALF_UP));
        order.setGrossAmount(charges.grossAmount());
        order.setBrokerage(charges.brokerage());
        order.setStt(charges.stt());
        order.setExchangeCharges(charges.exchangeCharges());
        order.setGst(charges.gst());
        order.setTotalCharges(charges.totalCharges());
        order.setNetAmount(charges.netAmount());
        order.setRealizedPnl(realizedPnl);
        order.setStatus("FILLED");
        return order;
    }
}
