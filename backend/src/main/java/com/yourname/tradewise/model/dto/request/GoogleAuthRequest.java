// Request DTO containing Google Sign-In ID token or Web OAuth access token; validated by AuthController and verified by AuthService.
package com.yourname.tradewise.model.dto.request;

public record GoogleAuthRequest(
        String idToken,
        String accessToken
) {
}
