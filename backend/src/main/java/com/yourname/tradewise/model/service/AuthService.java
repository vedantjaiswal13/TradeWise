// Handles email/Google authentication, login rate limiting, JWT issuance, and account reset; called by AuthController and UserController.
package com.yourname.tradewise.model.service;

import com.google.api.client.googleapis.auth.oauth2.GoogleIdToken;
import com.google.api.client.googleapis.auth.oauth2.GoogleIdTokenVerifier;
import com.google.api.client.http.javanet.NetHttpTransport;
import com.google.api.client.json.gson.GsonFactory;
import com.yourname.tradewise.config.TradingProperties;
import com.yourname.tradewise.model.dto.request.LoginRequest;
import com.yourname.tradewise.model.dto.request.SignupRequest;
import com.yourname.tradewise.model.dto.response.AuthResponse;
import com.yourname.tradewise.model.dto.response.UserResponse;
import com.yourname.tradewise.model.entity.Account;
import com.yourname.tradewise.model.entity.User;
import com.yourname.tradewise.model.repository.AccountRepository;
import com.yourname.tradewise.model.repository.HoldingRepository;
import com.yourname.tradewise.model.repository.OrderRepository;
import com.yourname.tradewise.model.repository.PortfolioSnapshotRepository;
import com.yourname.tradewise.model.repository.UserRepository;
import com.yourname.tradewise.security.JwtService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.Collections;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedDeque;

@Service
public class AuthService {

    private static final int MAX_LOGIN_ATTEMPTS_PER_MIN = 10;

    private final UserRepository userRepository;
    private final AccountRepository accountRepository;
    private final HoldingRepository holdingRepository;
    private final OrderRepository orderRepository;
    private final PortfolioSnapshotRepository snapshotRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final TradingProperties tradingProperties;
    private final String googleClientId;
    private final Map<String, Deque<Instant>> loginAttempts = new ConcurrentHashMap<>();

    public AuthService(
            UserRepository userRepository,
            AccountRepository accountRepository,
            HoldingRepository holdingRepository,
            OrderRepository orderRepository,
            PortfolioSnapshotRepository snapshotRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService,
            TradingProperties tradingProperties,
            @Value("${tradewise.google.client-id:}") String googleClientId
    ) {
        this.userRepository = userRepository;
        this.accountRepository = accountRepository;
        this.holdingRepository = holdingRepository;
        this.orderRepository = orderRepository;
        this.snapshotRepository = snapshotRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.tradingProperties = tradingProperties;
        this.googleClientId = googleClientId;
    }

    @Transactional
    public AuthResponse signup(SignupRequest request) {
        String email = request.email().trim().toLowerCase();
        if (userRepository.existsByEmail(email)) {
            throw new IllegalStateException("An account with this email already exists");
        }
        User user = new User();
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setFullName(request.fullName().trim());
        user.setAuthProvider("LOCAL");
        user = userRepository.save(user);

        createInitialAccount(user.getId());
        return issueTokens(user);
    }

    public AuthResponse login(LoginRequest request, String clientIp) {
        String rateKey = clientIp + ":" + request.email().trim().toLowerCase();
        checkLoginRateLimit(rateKey);

        User user = userRepository.findByEmail(request.email().trim().toLowerCase())
                .orElseThrow(() -> new BadCredentialsException("Invalid email or password"));
        if (user.getPasswordHash() == null || !passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new BadCredentialsException("Invalid email or password");
        }
        return issueTokens(user);
    }

    @Transactional
    public AuthResponse loginWithGoogle(String idTokenString, String accessTokenString) {
        GoogleUserInfo userInfo = resolveGoogleUser(idTokenString, accessTokenString);
        String googleSub = userInfo.sub();
        String email = userInfo.email().toLowerCase();
        String name = userInfo.name() != null ? userInfo.name() : email;
        String picture = userInfo.picture();

        User user = userRepository.findByGoogleSub(googleSub)
                .or(() -> userRepository.findByEmail(email))
                .orElseGet(() -> {
                    User created = new User();
                    created.setEmail(email);
                    created.setFullName(name);
                    created.setAvatarUrl(picture);
                    created.setAuthProvider("GOOGLE");
                    created.setGoogleSub(googleSub);
                    User saved = userRepository.save(created);
                    createInitialAccount(saved.getId());
                    return saved;
                });

        if (user.getGoogleSub() == null) {
            user.setGoogleSub(googleSub);
            if (user.getAvatarUrl() == null && picture != null) {
                user.setAvatarUrl(picture);
            }
            user = userRepository.save(user);
        }
        return issueTokens(user);
    }

    public AuthResponse refresh(String refreshToken) {
        if (!jwtService.isTokenValid(refreshToken, "REFRESH")) {
            throw new BadCredentialsException("Invalid or expired refresh token");
        }
        Long userId = jwtService.extractUserId(refreshToken);
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new BadCredentialsException("User not found"));
        return issueTokens(user);
    }

    public UserResponse getCurrentUser(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("User not found"));
        return UserResponse.from(user);
    }

    @Transactional
    public void resetAccount(Long userId) {
        Account account = accountRepository.findByUserIdForUpdate(userId)
                .orElseThrow(() -> new IllegalArgumentException("Account not found"));
        holdingRepository.deleteByUserId(userId);
        orderRepository.deleteByUserId(userId);
        snapshotRepository.deleteByUserId(userId);
        account.setCashBalance(tradingProperties.initialCapital());
        accountRepository.save(account);
    }

    private void createInitialAccount(Long userId) {
        Account account = new Account();
        account.setUserId(userId);
        account.setInitialCapital(tradingProperties.initialCapital());
        account.setCashBalance(tradingProperties.initialCapital());
        accountRepository.save(account);
    }

    private AuthResponse issueTokens(User user) {
        String access = jwtService.generateAccessToken(user.getId(), user.getEmail());
        String refresh = jwtService.generateRefreshToken(user.getId(), user.getEmail());
        return new AuthResponse(access, refresh, UserResponse.from(user));
    }

    private void checkLoginRateLimit(String key) {
        Instant cutoff = Instant.now().minusSeconds(60);
        Deque<Instant> attempts = loginAttempts.computeIfAbsent(key, k -> new ConcurrentLinkedDeque<>());
        synchronized (attempts) {
            while (!attempts.isEmpty() && attempts.peekFirst().isBefore(cutoff)) {
                attempts.pollFirst();
            }
            if (attempts.size() >= MAX_LOGIN_ATTEMPTS_PER_MIN) {
                throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS,
                        "Too many login attempts. Please wait a minute and try again.");
            }
            attempts.addLast(Instant.now());
        }
    }

    private GoogleIdToken.Payload verifyGoogleToken(String idTokenString) {
        try {
            GoogleIdTokenVerifier verifier = new GoogleIdTokenVerifier.Builder(
                    new NetHttpTransport(), GsonFactory.getDefaultInstance())
                    .setAudience(Collections.singletonList(googleClientId))
                    .build();
            GoogleIdToken idToken = verifier.verify(idTokenString);
            if (idToken == null) {
                throw new BadCredentialsException("Invalid Google ID token");
            }
            return idToken.getPayload();
        } catch (BadCredentialsException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new BadCredentialsException("Failed to verify Google ID token");
        }
    }

    private record GoogleUserInfo(String sub, String email, String name, String picture) {}

    private GoogleUserInfo resolveGoogleUser(String idTokenString, String accessTokenString) {
        if (idTokenString != null && !idTokenString.isBlank()
                && googleClientId != null && !googleClientId.isBlank()) {
            try {
                GoogleIdToken.Payload payload = verifyGoogleToken(idTokenString);
                return new GoogleUserInfo(
                        payload.getSubject(),
                        payload.getEmail().toLowerCase(),
                        payload.get("name") != null ? payload.get("name").toString() : payload.getEmail(),
                        payload.get("picture") != null ? payload.get("picture").toString() : null
                );
            } catch (BadCredentialsException ex) {
                if (accessTokenString == null || accessTokenString.isBlank()) {
                    throw ex;
                }
                return fetchGoogleUserInfo(accessTokenString);
            }
        }
        if (accessTokenString != null && !accessTokenString.isBlank()) {
            return fetchGoogleUserInfo(accessTokenString);
        }
        throw new BadCredentialsException("Google token is required");
    }

    private GoogleUserInfo fetchGoogleUserInfo(String accessToken) {
        try {
            var client = java.net.http.HttpClient.newHttpClient();
            var req = java.net.http.HttpRequest.newBuilder()
                    .uri(java.net.URI.create("https://www.googleapis.com/oauth2/v3/userinfo"))
                    .header("Authorization", "Bearer " + accessToken)
                    .GET()
                    .build();
            var res = client.send(req, java.net.http.HttpResponse.BodyHandlers.ofString());
            if (res.statusCode() != 200) {
                throw new BadCredentialsException("Invalid Google access token");
            }
            var node = new com.fasterxml.jackson.databind.ObjectMapper().readTree(res.body());
            String sub = node.path("sub").asText("");
            String email = node.path("email").asText("");
            if (sub.isBlank() || email.isBlank()) {
                throw new BadCredentialsException("Incomplete Google profile");
            }
            return new GoogleUserInfo(
                    sub,
                    email,
                    node.path("name").asText(email),
                    node.path("picture").asText(null)
            );
        } catch (BadCredentialsException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new BadCredentialsException("Failed to verify Google access token");
        }
    }
}
