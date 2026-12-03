// Configures Spring WebSocket endpoint /ws/prices with CORS origin restrictions; loaded by Spring Boot on startup.
package com.yourname.tradewise.config;

import com.yourname.tradewise.controller.PriceSocketController;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.socket.config.annotation.EnableWebSocket;
import org.springframework.web.socket.config.annotation.WebSocketConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry;

import java.util.Arrays;

@Configuration
@EnableWebSocket
public class WebSocketConfig implements WebSocketConfigurer {

    private final PriceSocketController priceSocketController;
    private final String allowedOrigins;

    public WebSocketConfig(
            PriceSocketController priceSocketController,
            @Value("${tradewise.cors.allowed-origins}") String allowedOrigins
    ) {
        this.priceSocketController = priceSocketController;
        this.allowedOrigins = allowedOrigins;
    }

    @Override
    public void registerWebSocketHandlers(WebSocketHandlerRegistry registry) {
        String[] origins = Arrays.stream(allowedOrigins.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .toArray(String[]::new);
        registry.addHandler(priceSocketController, "/ws/prices")
                .setAllowedOrigins(origins.length > 0 ? origins : new String[]{"*"});
    }
}
