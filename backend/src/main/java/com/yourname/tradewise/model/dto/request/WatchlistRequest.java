// Request DTO for adding a symbol to the user's watchlist; validated by WatchlistController.
package com.yourname.tradewise.model.dto.request;

import jakarta.validation.constraints.NotBlank;

public record WatchlistRequest(
        @NotBlank String symbol
) {
}
