// Runs a 20-day momentum vs equal-weight Nifty 100 and Nifty 50 index backtest using daily candles; called by BacktestController.
package com.yourname.tradewise.model.service;

import com.yourname.tradewise.integration.MarketDataProvider;
import com.yourname.tradewise.model.dto.response.BacktestResponse;
import com.yourname.tradewise.model.dto.response.BacktestResponse.BacktestPoint;
import com.yourname.tradewise.model.dto.response.CandleResponse;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class BacktestService {

    private static final String DISCLAIMER = "Educational simulation. Not investment advice.";
    private static final List<String> UNIVERSE = List.of(
            "RELIANCE", "TCS", "HDFCBANK", "INFY", "ICICIBANK",
            "SBIN", "BHARTIARTL", "ITC", "LT", "MARUTI"
    );
    private static final int LOOKBACK = 20;

    private final StockService stockService;
    private final MarketDataProvider marketDataProvider;

    public BacktestService(StockService stockService, MarketDataProvider marketDataProvider) {
        this.stockService = stockService;
        this.marketDataProvider = marketDataProvider;
    }

    public BacktestResponse runMomentumBacktest(String rawRange) {
        String range = (rawRange == null || rawRange.isBlank()) ? "6M" : rawRange.trim().toUpperCase();

        Map<String, List<CandleResponse>> universeCandles = new LinkedHashMap<>();
        int minLen = Integer.MAX_VALUE;
        for (String symbol : UNIVERSE) {
            List<CandleResponse> candles = stockService.getCandles(symbol, range);
            if (candles.size() > LOOKBACK + 5) {
                universeCandles.put(symbol, candles);
                minLen = Math.min(minLen, candles.size());
            }
        }
        List<CandleResponse> niftyCandles = marketDataProvider.fetchCandles("NIFTY50", "NSE_INDEX|Nifty 50", range);
        if (!niftyCandles.isEmpty()) {
            minLen = Math.min(minLen, niftyCandles.size());
        }

        if (universeCandles.isEmpty() || minLen <= LOOKBACK + 1) {
            return new BacktestResponse(range, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, List.of(), DISCLAIMER);
        }

        double momentumNav = 100.0;
        double equalNav = 100.0;
        double niftyNav = 100.0;
        List<BacktestPoint> curve = new ArrayList<>();

        List<List<CandleResponse>> seriesList = new ArrayList<>(universeCandles.values());
        int offsetDiff = seriesList.getFirst().size() - minLen;

        for (int i = LOOKBACK; i < minLen; i++) {
            double equalDayRet = 0.0;
            List<Double> momScores = new ArrayList<>();
            List<Double> dayReturns = new ArrayList<>();

            for (List<CandleResponse> s : seriesList) {
                int idx = i + (s.size() - minLen);
                double prevClose = s.get(idx - 1).close().doubleValue();
                double close = s.get(idx).close().doubleValue();
                double pastClose = s.get(idx - LOOKBACK).close().doubleValue();
                double dayRet = prevClose > 0 ? (close - prevClose) / prevClose : 0.0;
                double mom = pastClose > 0 ? (prevClose - pastClose) / pastClose : 0.0;
                equalDayRet += dayRet;
                momScores.add(mom);
                dayReturns.add(dayRet);
            }
            equalDayRet /= seriesList.size();

            // Top-half momentum basket
            List<Integer> orderIdx = new ArrayList<>();
            for (int k = 0; k < seriesList.size(); k++) orderIdx.add(k);
            orderIdx.sort((a, b) -> Double.compare(momScores.get(b), momScores.get(a)));
            int topK = Math.max(1, seriesList.size() / 2);
            double momDayRet = 0.0;
            for (int k = 0; k < topK; k++) {
                momDayRet += dayReturns.get(orderIdx.get(k));
            }
            momDayRet /= topK;

            momentumNav *= (1.0 + momDayRet);
            equalNav *= (1.0 + equalDayRet);

            if (!niftyCandles.isEmpty()) {
                int nIdx = i + (niftyCandles.size() - minLen);
                double nPrev = niftyCandles.get(nIdx - 1).close().doubleValue();
                double nCur = niftyCandles.get(nIdx).close().doubleValue();
                double nRet = nPrev > 0 ? (nCur - nPrev) / nPrev : 0.0;
                niftyNav *= (1.0 + nRet);
            }

            String dateStr = seriesList.getFirst().get(i + offsetDiff).timestamp();
            if (dateStr.length() > 10) {
                dateStr = dateStr.substring(0, 10);
            }
            curve.add(new BacktestPoint(
                    dateStr,
                    BigDecimal.valueOf(momentumNav - 100.0).setScale(2, RoundingMode.HALF_UP),
                    BigDecimal.valueOf(equalNav - 100.0).setScale(2, RoundingMode.HALF_UP),
                    BigDecimal.valueOf(niftyNav - 100.0).setScale(2, RoundingMode.HALF_UP)
            ));
        }

        BacktestPoint last = curve.getLast();
        return new BacktestResponse(
                range,
                last.momentum(),
                last.equalWeight(),
                last.nifty50(),
                curve,
                DISCLAIMER
        );
    }
}
