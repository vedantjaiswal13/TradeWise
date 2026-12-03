// Tracks WebSocket client subscriptions and active watched/held symbols, broadcasting live QuoteResponse updates; called by PriceSocketController and UpstoxFeedClient.
package com.yourname.tradewise.cache;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.yourname.tradewise.model.dto.response.QuoteResponse;
import com.yourname.tradewise.model.repository.HoldingRepository;
import com.yourname.tradewise.model.repository.WatchlistRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class PriceBroadcaster {

    private static final Logger log = LoggerFactory.getLogger(PriceBroadcaster.class);

    private final Map<WebSocketSession, Set<String>> sessionSubscriptions = new ConcurrentHashMap<>();
    private final HoldingRepository holdingRepository;
    private final WatchlistRepository watchlistRepository;
    private final ObjectMapper objectMapper;

    public PriceBroadcaster(
            HoldingRepository holdingRepository,
            WatchlistRepository watchlistRepository,
            ObjectMapper objectMapper
    ) {
        this.holdingRepository = holdingRepository;
        this.watchlistRepository = watchlistRepository;
        this.objectMapper = objectMapper;
    }

    public void register(WebSocketSession session) {
        sessionSubscriptions.put(session, ConcurrentHashMap.newKeySet());
    }

    public void unregister(WebSocketSession session) {
        sessionSubscriptions.remove(session);
    }

    public void subscribe(WebSocketSession session, Set<String> symbols) {
        Set<String> set = sessionSubscriptions.computeIfAbsent(session, s -> ConcurrentHashMap.newKeySet());
        for (String sym : symbols) {
            if (sym != null && !sym.isBlank()) {
                set.add(sym.trim().toUpperCase());
            }
        }
    }

    public void unsubscribe(WebSocketSession session, Set<String> symbols) {
        Set<String> set = sessionSubscriptions.get(session);
        if (set == null) {
            return;
        }
        for (String sym : symbols) {
            if (sym != null) {
                set.remove(sym.trim().toUpperCase());
            }
        }
    }

    public Set<String> getActiveSymbols() {
        Set<String> active = new HashSet<>();
        active.addAll(holdingRepository.findAllDistinctHeldSymbols());
        active.addAll(watchlistRepository.findAllDistinctWatchedSymbols());
        for (Set<String> subs : sessionSubscriptions.values()) {
            active.addAll(subs);
        }
        return active;
    }

    public boolean hasConnectedClients() {
        return !sessionSubscriptions.isEmpty();
    }

    public void broadcastQuote(QuoteResponse quote) {
        if (quote == null || sessionSubscriptions.isEmpty()) {
            return;
        }
        String payload;
        try {
            payload = objectMapper.writeValueAsString(quote);
        } catch (Exception ex) {
            log.warn("Failed to serialize quote for {}: {}", quote.symbol(), ex.getMessage());
            return;
        }
        TextMessage message = new TextMessage(payload);
        for (Map.Entry<WebSocketSession, Set<String>> entry : sessionSubscriptions.entrySet()) {
            WebSocketSession session = entry.getKey();
            if (!session.isOpen()) {
                sessionSubscriptions.remove(session);
                continue;
            }
            if (entry.getValue().contains(quote.symbol())) {
                try {
                    synchronized (session) {
                        session.sendMessage(message);
                    }
                } catch (Exception ex) {
                    log.debug("Failed sending WS quote to {}: {}", session.getId(), ex.getMessage());
                }
            }
        }
    }
}
