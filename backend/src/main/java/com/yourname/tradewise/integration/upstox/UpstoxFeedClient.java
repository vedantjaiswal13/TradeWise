// Manages the single live price feed (Upstox Market Data Feed V3 WebSocket when token is set, or scheduled Yahoo Finance polling fallback) and pushes to PriceBroadcaster.
package com.yourname.tradewise.integration.upstox;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.upstox.marketdatafeederv3udapi.rpc.proto.MarketDataFeedV3;
import com.yourname.tradewise.cache.PriceBroadcaster;
import com.yourname.tradewise.cache.PriceCache;
import com.yourname.tradewise.cache.PriceCache.CachedQuote;
import com.yourname.tradewise.config.UpstoxProperties;
import com.yourname.tradewise.model.dto.response.QuoteResponse;
import com.yourname.tradewise.model.service.MarketHoursService;
import com.yourname.tradewise.model.service.StockService;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.WebSocket;
import java.nio.ByteBuffer;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

@Component
public class UpstoxFeedClient implements WebSocket.Listener {

    private static final Logger log = LoggerFactory.getLogger(UpstoxFeedClient.class);

    private final UpstoxProperties properties;
    private final InstrumentLoader instrumentLoader;
    private final PriceCache priceCache;
    private final PriceBroadcaster broadcaster;
    private final StockService stockService;
    private final MarketHoursService marketHoursService;
    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;
    private final ScheduledExecutorService reconnectExecutor = Executors.newSingleThreadScheduledExecutor();
    private final AtomicInteger reconnectAttempt = new AtomicInteger(0);

    private volatile WebSocket activeSocket;

    public UpstoxFeedClient(
            UpstoxProperties properties,
            InstrumentLoader instrumentLoader,
            PriceCache priceCache,
            PriceBroadcaster broadcaster,
            StockService stockService,
            MarketHoursService marketHoursService,
            ObjectMapper objectMapper
    ) {
        this.properties = properties;
        this.instrumentLoader = instrumentLoader;
        this.priceCache = priceCache;
        this.broadcaster = broadcaster;
        this.stockService = stockService;
        this.marketHoursService = marketHoursService;
        this.objectMapper = objectMapper;
        this.httpClient = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
    }

    @PostConstruct
    public void start() {
        if (hasUpstoxToken()) {
            connectUpstoxFeed();
        } else {
            log.info("UPSTOX_ANALYTICS_TOKEN not set; using scheduled Yahoo Finance NSE quote polling for live WebSocket push.");
        }
    }

    @PreDestroy
    public void stop() {
        if (activeSocket != null) {
            activeSocket.sendClose(WebSocket.NORMAL_CLOSURE, "shutdown");
        }
        reconnectExecutor.shutdownNow();
    }

    @Scheduled(fixedDelay = 5000)
    public void syncAndPoll() {
        Set<String> activeSymbols = broadcaster.getActiveSymbols();
        if (activeSymbols.isEmpty()) {
            return;
        }
        if (hasUpstoxToken()) {
            if (activeSocket != null) {
                sendSubscription(activeSymbols);
            }
            return;
        }
        if (!broadcaster.hasConnectedClients() && !marketHoursService.isMarketOpen()) {
            return;
        }
        for (String symbol : activeSymbols) {
            try {
                QuoteResponse quote = stockService.getQuote(symbol);
                broadcaster.broadcastQuote(quote);
            } catch (Exception ex) {
                log.debug("Polling fallback failed for {}: {}", symbol, ex.getMessage());
            }
        }
    }

    private void connectUpstoxFeed() {
        try {
            HttpRequest authReq = HttpRequest.newBuilder()
                    .uri(URI.create(properties.baseUrl() + "/v3/feed/market-data-feed/authorize"))
                    .header("Accept", "application/json")
                    .header("Authorization", "Bearer " + properties.analyticsToken())
                    .GET()
                    .build();
            HttpResponse<String> authResp = httpClient.send(authReq, HttpResponse.BodyHandlers.ofString());
            if (authResp.statusCode() != 200) {
                scheduleReconnect();
                return;
            }
            JsonNode root = objectMapper.readTree(authResp.body());
            String wsUrl = root.path("data").path("authorized_redirect_uri").asText("");
            if (wsUrl.isBlank()) {
                scheduleReconnect();
                return;
            }
            httpClient.newWebSocketBuilder()
                    .buildAsync(URI.create(wsUrl), this)
                    .thenAccept(ws -> {
                        this.activeSocket = ws;
                        reconnectAttempt.set(0);
                        log.info("Connected to Upstox Market Data Feed V3 WebSocket");
                        sendSubscription(broadcaster.getActiveSymbols());
                    })
                    .exceptionally(ex -> {
                        log.warn("Upstox WS connect failed: {}", ex.getMessage());
                        scheduleReconnect();
                        return null;
                    });
        } catch (Exception ex) {
            log.warn("Upstox WS authorize failed: {}", ex.getMessage());
            scheduleReconnect();
        }
    }

    private void sendSubscription(Set<String> symbols) {
        if (activeSocket == null || symbols.isEmpty()) {
            return;
        }
        List<String> keys = symbols.stream()
                .map(s -> instrumentLoader.getInstrumentKey(s).orElse(null))
                .filter(k -> k != null && !k.isBlank())
                .limit(properties.maxFeedSubscriptions())
                .toList();
        if (keys.isEmpty()) {
            return;
        }
        try {
            Map<String, Object> payload = Map.of(
                    "guid", "tradewise-feed",
                    "method", "sub",
                    "data", Map.of("mode", "ltpc", "instrumentKeys", keys)
            );
            byte[] bytes = objectMapper.writeValueAsBytes(payload);
            activeSocket.sendBinary(ByteBuffer.wrap(bytes), true);
        } catch (Exception ex) {
            log.debug("Failed to send Upstox subscription: {}", ex.getMessage());
        }
    }

    @Override
    public CompletionStage<?> onBinary(WebSocket webSocket, ByteBuffer data, boolean last) {
        try {
            byte[] bytes = new byte[data.remaining()];
            data.get(bytes);
            MarketDataFeedV3.FeedResponse feed = MarketDataFeedV3.FeedResponse.parseFrom(bytes);
            feed.getFeedsMap().forEach((instrumentKey, entry) -> {
                String symbol = instrumentLoader.getSymbol(instrumentKey).orElse(null);
                if (symbol != null && entry.hasLtpc()) {
                    MarketDataFeedV3.LTPC ltpc = entry.getLtpc();
                    BigDecimal ltp = BigDecimal.valueOf(ltpc.getLtp()).setScale(4, RoundingMode.HALF_UP);
                    BigDecimal cp = BigDecimal.valueOf(ltpc.getCp()).setScale(4, RoundingMode.HALF_UP);
                    CachedQuote cached = new CachedQuote(symbol, instrumentKey, ltp, cp, 0L, Instant.now(), true);
                    priceCache.putQuote(cached);
                    broadcaster.broadcastQuote(stockService.toQuoteResponse(cached, false));
                }
            });
        } catch (Exception ex) {
            log.debug("Failed to decode Upstox protobuf frame: {}", ex.getMessage());
        }
        webSocket.request(1);
        return null;
    }

    @Override
    public CompletionStage<?> onClose(WebSocket webSocket, int statusCode, String reason) {
        this.activeSocket = null;
        log.warn("Upstox WS closed ({}): {}", statusCode, reason);
        scheduleReconnect();
        return null;
    }

    @Override
    public void onError(WebSocket webSocket, Throwable error) {
        this.activeSocket = null;
        log.warn("Upstox WS error: {}", error.getMessage());
        scheduleReconnect();
    }

    private void scheduleReconnect() {
        if (!hasUpstoxToken()) {
            return;
        }
        int attempt = reconnectAttempt.incrementAndGet();
        long delaySec = Math.min(60, (long) Math.pow(2, Math.min(attempt, 6)));
        reconnectExecutor.schedule(this::connectUpstoxFeed, delaySec, TimeUnit.SECONDS);
    }

    private boolean hasUpstoxToken() {
        return properties.analyticsToken() != null && !properties.analyticsToken().isBlank();
    }
}
