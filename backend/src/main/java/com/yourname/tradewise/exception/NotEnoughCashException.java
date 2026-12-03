// Thrown when a user attempts to buy shares without sufficient virtual cash; thrown by TradingService and handled by GlobalExceptionHandler.
package com.yourname.tradewise.exception;

public class NotEnoughCashException extends RuntimeException {
    public NotEnoughCashException(String message) {
        super(message);
    }
}
