// Standard JSON error payload returned to clients; constructed by GlobalExceptionHandler.
package com.yourname.tradewise.exception;

import java.time.Instant;

public record ApiError(
        int status,
        String code,
        String message,
        Instant timestamp
) {
    public static ApiError of(int status, String code, String message) {
        return new ApiError(status, code, message, Instant.now());
    }
}
