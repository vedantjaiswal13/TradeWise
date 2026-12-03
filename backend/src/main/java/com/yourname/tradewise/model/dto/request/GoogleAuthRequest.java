// Request DTO containing Google Sign-In ID token; validated by AuthController and verified by AuthService.
package com.yourname.tradewise.model.dto.request;

import jakarta.validation.constraints.NotBlank;

public record GoogleAuthRequest(
        @NotBlank String idToken
) {
}
