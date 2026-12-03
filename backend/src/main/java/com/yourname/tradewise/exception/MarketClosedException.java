// Thrown when an order is placed while NSE is closed; thrown by TradingService and handled by GlobalExceptionHandler.
package com.yourname.tradewise.exception;

public class MarketClosedException extends RuntimeException {
    public MarketClosedException(String message) {
        super(message);
    }
}
