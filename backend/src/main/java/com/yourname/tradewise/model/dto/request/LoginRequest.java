// Request DTO for email/password login; validated by AuthController and processed by AuthService.
package com.yourname.tradewise.model.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record LoginRequest(
        @NotBlank @Email String email,
        @NotBlank String password
) {
}
