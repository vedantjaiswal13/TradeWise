// Response DTO containing JWT access and refresh tokens plus user info; returned by AuthController.
package com.yourname.tradewise.model.dto.response;

public record AuthResponse(
        String accessToken,
        String refreshToken,
        UserResponse user
) {
}
