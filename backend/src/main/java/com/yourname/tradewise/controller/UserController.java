// REST controller for user profile and account reset; delegates to AuthService.
package com.yourname.tradewise.controller;

import com.yourname.tradewise.model.dto.response.UserResponse;
import com.yourname.tradewise.model.service.AuthService;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/user")
public class UserController {

    private final AuthService authService;

    public UserController(AuthService authService) {
        this.authService = authService;
    }

    @GetMapping("/me")
    public UserResponse me(Authentication authentication) {
        Long userId = (Long) authentication.getPrincipal();
        return authService.getCurrentUser(userId);
    }

    @PostMapping("/reset-account")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void resetAccount(Authentication authentication) {
        Long userId = (Long) authentication.getPrincipal();
        authService.resetAccount(userId);
    }
}
