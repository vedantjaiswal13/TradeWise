// WebSocket handler at /ws/prices for live quote subscriptions; registered in WebSocketConfig and delegates to PriceBroadcaster and StockService.
package com.yourname.tradewise.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.yourname.tradewise.cache.PriceBroadcaster;
import com.yourname.tradewise.model.dto.response.QuoteResponse;
import com.yourname.tradewise.model.service.StockService;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import java.util.HashSet;
import java.util.Set;

@Component
public class PriceSocketController extends TextWebSocketHandler {

    private final PriceBroadcaster broadcaster;
    private final StockService stockService;
    private final ObjectMapper objectMapper;

    public PriceSocketController(
            PriceBroadcaster broadcaster,
            StockService stockService,
            ObjectMapper objectMapper
    ) {
        this.broadcaster = broadcaster;
        this.stockService = stockService;
        this.objectMapper = objectMapper;
    }

    @Override
    public void afterConnectionEstablished(WebSocketSession session) {
        broadcaster.register(session);
    }

    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) throws Exception {
        JsonNode root = objectMapper.readTree(message.getPayload());
        String action = root.path("action").asText("");
        Set<String> symbols = new HashSet<>();
        JsonNode arr = root.path("symbols");
        if (arr.isArray()) {
            for (JsonNode n : arr) {
                if (!n.asText("").isBlank()) {
                    symbols.add(n.asText().trim().toUpperCase());
                }
            }
        }
        if ("subscribe".equalsIgnoreCase(action)) {
            broadcaster.subscribe(session, symbols);
            for (String sym : symbols) {
                try {
                    QuoteResponse quote = stockService.getQuote(sym);
                    synchronized (session) {
                        session.sendMessage(new TextMessage(objectMapper.writeValueAsString(quote)));
                    }
                } catch (Exception ignored) {
                }
            }
        } else if ("unsubscribe".equalsIgnoreCase(action)) {
            broadcaster.unsubscribe(session, symbols);
        }
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        broadcaster.unregister(session);
    }
}
