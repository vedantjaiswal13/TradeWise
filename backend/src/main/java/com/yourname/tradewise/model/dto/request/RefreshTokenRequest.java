// Request DTO for refreshing JWT access tokens; validated by AuthController and processed by AuthService.
package com.yourname.tradewise.model.dto.request;

import jakarta.validation.constraints.NotBlank;

public record RefreshTokenRequest(
        @NotBlank String refreshToken
) {
}
