// REST controller for authentication endpoints (signup, login, Google Sign-In, refresh); delegates to AuthService.
package com.yourname.tradewise.controller;

import com.yourname.tradewise.model.dto.request.GoogleAuthRequest;
import com.yourname.tradewise.model.dto.request.LoginRequest;
import com.yourname.tradewise.model.dto.request.RefreshTokenRequest;
import com.yourname.tradewise.model.dto.request.SignupRequest;
import com.yourname.tradewise.model.dto.response.AuthResponse;
import com.yourname.tradewise.model.service.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/signup")
    @ResponseStatus(HttpStatus.CREATED)
    public AuthResponse signup(@Valid @RequestBody SignupRequest request) {
        return authService.signup(request);
    }

    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest request, HttpServletRequest httpRequest) {
        String clientIp = httpRequest.getRemoteAddr();
        return authService.login(request, clientIp);
    }

    @PostMapping("/google")
    public AuthResponse googleLogin(@RequestBody GoogleAuthRequest request) {
        return authService.loginWithGoogle(request.idToken(), request.accessToken());
    }

    @PostMapping("/refresh")
    public AuthResponse refresh(@Valid @RequestBody RefreshTokenRequest request) {
        return authService.refresh(request.refreshToken());
    }
}
