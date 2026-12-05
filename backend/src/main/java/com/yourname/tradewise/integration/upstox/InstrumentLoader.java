// Downloads Upstox NSE instrument master at startup and daily, filtering to Nifty 100 equities; called by StockService and UpstoxFeedClient.
package com.yourname.tradewise.integration.upstox;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.core.JsonToken;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.yourname.tradewise.config.UpstoxProperties;
import com.yourname.tradewise.model.entity.StockSectorMap;
import com.yourname.tradewise.model.repository.StockSectorRepository;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.zip.GZIPInputStream;

@Component
public class InstrumentLoader {

    private static final Logger log = LoggerFactory.getLogger(InstrumentLoader.class);

    private final UpstoxProperties properties;
    private final StockSectorRepository sectorRepository;
    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;

    private final Map<String, String> symbolToKey = new ConcurrentHashMap<>();
    private final Map<String, String> keyToSymbol = new ConcurrentHashMap<>();
    private final Map<String, StockSectorMap> nifty100Map = new ConcurrentHashMap<>();

    public InstrumentLoader(
            UpstoxProperties properties,
            StockSectorRepository sectorRepository,
            ObjectMapper objectMapper
    ) {
        this.properties = properties;
        this.sectorRepository = sectorRepository;
        this.objectMapper = objectMapper;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(15))
                .build();
    }

    @PostConstruct
    public void init() {
        loadFallbackFromDatabase();
        refreshInstruments();
    }

    private void loadFallbackFromDatabase() {
        for (StockSectorMap row : sectorRepository.findAll()) {
            String symbol = row.getSymbol().toUpperCase();
            String key = "NSE_EQ|" + row.getIsin();
            nifty100Map.put(symbol, row);
            symbolToKey.put(symbol, key);
            keyToSymbol.put(key, symbol);
        }
        symbolToKey.put("NIFTY50", "NSE_INDEX|Nifty 50");
        keyToSymbol.put("NSE_INDEX|Nifty 50", "NIFTY50");
        symbolToKey.put("BANKNIFTY", "NSE_INDEX|Nifty Bank");
        keyToSymbol.put("NSE_INDEX|Nifty Bank", "BANKNIFTY");
        symbolToKey.put("SENSEX", "BSE_INDEX|SENSEX");
        keyToSymbol.put("BSE_INDEX|SENSEX", "SENSEX");
        log.info("Loaded {} Nifty 100 symbols + 3 indices", nifty100Map.size());
    }

    @Scheduled(cron = "0 0 8 * * *", zone = "Asia/Kolkata")
    public void refreshInstruments() {
        String url = properties.instrumentsUrl();
        if (url == null || url.isBlank()) {
            return;
        }
        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .timeout(Duration.ofSeconds(30))
                    .GET()
                    .build();
            HttpResponse<InputStream> response = httpClient.send(request, HttpResponse.BodyHandlers.ofInputStream());
            if (response.statusCode() != 200) {
                log.warn("Upstox instruments download returned HTTP {}; keeping existing map", response.statusCode());
                return;
            }
            Set<String> allowedSymbols = nifty100Map.keySet();
            int matched = 0;
            try (GZIPInputStream gzip = new GZIPInputStream(response.body());
                 JsonParser parser = objectMapper.getFactory().createParser(gzip)) {
                if (parser.nextToken() == JsonToken.START_ARRAY) {
                    while (parser.nextToken() == JsonToken.START_OBJECT) {
                        JsonNode node = objectMapper.readTree(parser);
                        String segment = node.path("segment").asText("");
                        String type = node.path("instrument_type").asText("");
                        String symbol = node.path("trading_symbol").asText("").toUpperCase();
                        String instrumentKey = node.path("instrument_key").asText("");
                        if ("NSE_EQ".equals(segment) && "EQ".equals(type)
                                && allowedSymbols.contains(symbol) && !instrumentKey.isBlank()) {
                            symbolToKey.put(symbol, instrumentKey);
                            keyToSymbol.put(instrumentKey, symbol);
                            matched++;
                        }
                    }
                }
            }
            log.info("Refreshed Upstox NSE instruments: matched {} Nifty 100 equities", matched);
        } catch (Exception ex) {
            log.warn("Could not refresh Upstox instruments from {}: {}", url, ex.getMessage());
        }
    }

    public Optional<String> getInstrumentKey(String symbol) {
        if (symbol == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(symbolToKey.get(symbol.toUpperCase()));
    }

    public Optional<String> getSymbol(String instrumentKey) {
        if (instrumentKey == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(keyToSymbol.get(instrumentKey));
    }

    public Optional<StockSectorMap> getMetadata(String symbol) {
        if (symbol == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(nifty100Map.get(symbol.toUpperCase()));
    }

    public boolean isSupportedSymbol(String symbol) {
        return symbol != null && symbolToKey.containsKey(symbol.toUpperCase());
    }

    public Set<String> getAllSymbols() {
        return Set.copyOf(nifty100Map.keySet());
    }

    public Set<String> getAllSymbolsAndIndices() {
        return Set.copyOf(symbolToKey.keySet());
    }
}
