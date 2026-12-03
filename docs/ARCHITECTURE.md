# TradeWise Architecture

This document explains the three core data flows in plain English.

---

## 1. Live Price Flow

1. **Startup & Universe**: On startup, `InstrumentLoader` loads the 100 Nifty 100 symbols from `stock_sector_map` and downloads Upstox's `NSE.json.gz` master file to map each symbol to `NSE_EQ|<ISIN>`. It refreshes once a day at 08:00 IST.
2. **Upstream Feed**:
   - When `UPSTOX_ANALYTICS_TOKEN` is set, `UpstoxFeedClient` opens **one** WebSocket connection to Upstox Market Data Feed V3, subscribing only to symbols that at least one user holds, watches, or has open in the app (up to Upstox's 5,000-key limit). Binary protobuf frames are decoded into `CachedQuote` and stored in `PriceCache`.
   - When `UPSTOX_ANALYTICS_TOKEN` is not set, `UpstoxFeedClient` polls active symbols every 5 seconds via `YahooFinanceProvider` (`.NS` symbols) and updates `PriceCache`.
3. **Downstream Push & Fallback**:
   - `PriceBroadcaster` pushes updated `QuoteResponse` JSON over `/ws/prices` (`PriceSocketController`) to subscribed Flutter clients.
   - In Flutter, `WsClient` reconnects automatically if the socket drops, and `QuoteController` falls back to 10-second REST polling (`GET /api/stocks/{symbol}/quote`) while disconnected.
   - On the backend, if both WebSocket and REST fail, `StockService` serves the last cached price marked `stale = true`.

---

## 2. Buy Order Flow

1. **Preview**: When the user adjusts share quantity in `TradeSheet`, `TradeController` calls `POST /api/orders/preview`. `TradingService` reads the backend's latest price and `ChargesCalculator` computes estimated brokerage, STT, exchange charges, and 18% GST using `BigDecimal`.
2. **Submission**: On confirm, `OrderController` calls `TradingService.placeOrder(userId, request)`. Any price from the client is ignored.
3. **Atomic Transaction**:
   - `MarketHoursService` verifies NSE is open (09:15–15:30 IST, Mon–Fri, excluding holidays). If closed, `MarketClosedException` (HTTP 409) is thrown.
   - `AccountRepository.findByUserIdForUpdate(userId)` acquires a `PESSIMISTIC_WRITE` row lock on the user's `accounts` row in MySQL.
   - `TradingService` checks `cash_balance >= netAmount` (throwing `NotEnoughCashException` if insufficient), deducts cash, upserts the `holdings` row with the new weighted average price, and inserts the `orders` row—all in one database transaction.

---

## 3. Behavioral Insights Flow

1. **Data Collection**: When the user opens the Insights tab, `InsightsController` calls `InsightsService.getInsights(userId)`.
2. **Real Calculations (No Hardcoded Values)**:
   - Closed `SELL` orders from `orders` are passed to `TradeMetricsCalculator` for **Win Rate** and **Profit Factor**, and **Loss-Cut Discipline** compares recent vs earlier losing trade sizes.
   - If the user has fewer than 5 closed trades, `enoughTrades` is `false` and the UI displays `"Not enough trades yet"`.
   - Current `holdings` are joined against `stock_sector_map` to compute **Sector Concentration**.
   - `RiskAndBehaviorCalculator` computes the **Portfolio Risk Index (0–100)** from equity allocation, holding concentration (HHI), and top sector weight, and combines all metrics into the **Behavior Score (0–100)**.
3. **Backtest**: `BacktestService` fetches daily candles for Nifty 100 leaders and `NIFTY50` (`^NSEI`) and simulates a 20-day momentum basket against an equal-weight benchmark and the Nifty 50 index.
