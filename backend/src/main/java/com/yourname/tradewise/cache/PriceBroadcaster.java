// Tracks WebSocket subscriptions, permanently includes Nifty 100 + indices, and flushes batched quote updates at most once per second; called by PriceSocketController and UpstoxFeedClient.
package com.yourname.tradewise.cache;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.yourname.tradewise.integration.upstox.InstrumentLoader;
import com.yourname.tradewise.model.dto.response.QuoteResponse;
import com.yourname.tradewise.model.repository.HoldingRepository;
import com.yourname.tradewise.model.repository.WatchlistRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class PriceBroadcaster {

    private static final Logger log = LoggerFactory.getLogger(PriceBroadcaster.class);

    private final Map<WebSocketSession, Set<String>> sessionSubscriptions = new ConcurrentHashMap<>();
    private final Map<String, QuoteResponse> pendingBatch = new ConcurrentHashMap<>();
    private final InstrumentLoader instrumentLoader;
    private final HoldingRepository holdingRepository;
    private final WatchlistRepository watchlistRepository;
    private final ObjectMapper objectMapper;

    public PriceBroadcaster(
            InstrumentLoader instrumentLoader,
            HoldingRepository holdingRepository,
            WatchlistRepository watchlistRepository,
            ObjectMapper objectMapper
    ) {
        this.instrumentLoader = instrumentLoader;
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
        Set<String> active = new HashSet<>(instrumentLoader.getAllSymbolsAndIndices());
        active.addAll(holdingRepository.findAllDistinctHeldSymbols());
        active.addAll(watchlistRepository.findAllDistinctWatchedSymbols());
        for (Set<String> subs : sessionSubscriptions.values()) {
            if (!"ALL".equals(subs)) {
                active.addAll(subs);
            }
        }
        active.remove("ALL");
        return active;
    }

    public boolean hasConnectedClients() {
        return !sessionSubscriptions.isEmpty();
    }

    public void broadcastQuote(QuoteResponse quote) {
        if (quote != null && !sessionSubscriptions.isEmpty()) {
            pendingBatch.put(quote.symbol(), quote);
        }
    }

    @Scheduled(fixedRate = 1000)
    public void flushBatch() {
        if (pendingBatch.isEmpty() || sessionSubscriptions.isEmpty()) {
            return;
        }
        List<QuoteResponse> snapshot = new ArrayList<>(pendingBatch.values());
        pendingBatch.clear();

        for (Map.Entry<WebSocketSession, Set<String>> entry : sessionSubscriptions.entrySet()) {
            WebSocketSession session = entry.getKey();
            if (!session.isOpen()) {
                sessionSubscriptions.remove(session);
                continue;
            }
            Set<String> subs = entry.getValue();
            boolean subAll = subs.contains("ALL");
            List<QuoteResponse> filtered = subAll
                    ? snapshot
                    : snapshot.stream().filter(q -> subs.contains(q.symbol())).toList();
            if (filtered.isEmpty()) {
                continue;
            }
            try {
                String payload = objectMapper.writeValueAsString(Map.of(
                        "type", "batch",
                        "quotes", filtered
                ));
                synchronized (session) {
                    session.sendMessage(new TextMessage(payload));
                }
            } catch (Exception ex) {
                log.debug("Failed sending batched WS quotes to {}: {}", session.getId(), ex.getMessage());
            }
        }
    }
}
