# TradeWise — Indian Stock Market (NSE) Paper Trading Simulator

TradeWise is a full-stack paper trading and behavioral analytics app for NSE Nifty 100 stocks, built with **Flutter**, **Java 21 Spring Boot**, and **MySQL**.

> **Single-Instance Note:** `PriceCache` and WebSocket session state live in JVM memory. Run the backend as a **single instance** (1 replica on Railway).

---

## 1. Environment Variables (Backend)

| Variable | Required | Description |
|---|---|---|
| `MYSQLHOST` | Yes | MySQL host (provided by Railway MySQL) |
| `MYSQLPORT` | Yes | MySQL port (default `3306`) |
| `MYSQLUSER` | Yes | MySQL username |
| `MYSQLPASSWORD` | Yes | MySQL password |
| `MYSQLDATABASE` | Yes | MySQL database name |
| `PORT` | No | HTTP port (Railway sets automatically, default `8080`) |
| `JWT_SECRET` | Yes | Random 32+ character secret for signing JWTs |
| `UPSTOX_ANALYTICS_TOKEN` | No | Upstox 1-year read-only Analytics Token. If empty, backend automatically uses free Yahoo Finance NSE (`.NS`) quotes & candles. |
| `GOOGLE_CLIENT_ID` | No | Google OAuth Web Client ID for verifying Google Sign-In ID tokens |
| `CORS_ALLOWED_ORIGINS` | No | Comma-separated allowed origins (e.g. `https://your-app.com`) |
| `ENFORCE_MARKET_HOURS` | No | `true` (default) enforces 9:15–15:30 IST Mon–Fri; set `false` for after-hours testing |

---

## 2. Google Sign-In Setup

1. Open [Google Cloud Console](https://console.cloud.google.com/) -> **APIs & Services -> Credentials**.
2. Create an **OAuth 2.0 Client ID** of type **Web application** (this is your **Web Client ID**):
   - Set `GOOGLE_CLIENT_ID=<WEB_CLIENT_ID>` on the Spring Boot backend.
   - Pass `--dart-define=GOOGLE_SERVER_CLIENT_ID=<WEB_CLIENT_ID>` when building/running Flutter.
   - For Flutter Web, also set `<meta name="google-signin-client_id" content="<WEB_CLIENT_ID>">` in `app/web/index.html`.
3. Create an **OAuth 2.0 Client ID** of type **Android**:
   - Package name: `com.yourname.tradewise` (and `com.yourname.tradewise.dev` for dev flavor).
   - Add your debug/release SHA-1 fingerprint (`keytool -list -v -keystore ...`).

---

## 3. Deploy Backend on Railway (Docker + MySQL)

1. Push this repository to GitHub.
2. In [Railway](https://railway.app/), create a **New Project** -> **Add MySQL**.
3. Click **+ New -> GitHub Repo**, select your repo, and set **Root Directory** to `backend`.
4. Railway detects `backend/Dockerfile` automatically.
5. In the backend service's **Variables** tab:
   - Link MySQL variables: `MYSQLHOST=${{MySQL.MYSQLHOST}}`, `MYSQLPORT=${{MySQL.MYSQLPORT}}`, `MYSQLUSER=${{MySQL.MYSQLUSER}}`, `MYSQLPASSWORD=${{MySQL.MYSQLPASSWORD}}`, `MYSQLDATABASE=${{MySQL.MYSQLDATABASE}}`.
   - Set `JWT_SECRET` (at least 32 characters).
   - Optionally set `UPSTOX_ANALYTICS_TOKEN` and `GOOGLE_CLIENT_ID`.
6. Under **Settings -> Deploy**, set **Healthcheck Path** to `/actuator/health` and keep **Replicas = 1**.
7. Generate a public domain (e.g. `https://tradewise-backend-production.up.railway.app`).

---

## 4. Build Flutter Android Release (APK & AAB)

### Generate Release Keystore (once)
```powershell
keytool -genkey -v -keystore app/android/app/tradewise-release.jks -keyalg RSA -keysize 2048 -validity 10000 -alias tradewise
```
Create `app/android/key.properties` (never commit this file):
```properties
storePassword=YOUR_STORE_PASSWORD
keyPassword=YOUR_KEY_PASSWORD
keyAlias=tradewise
storeFile=tradewise-release.jks
```

### Build Commands
```powershell
cd app

# Release APK (prod flavor pointing to Railway URL)
flutter build apk --release --flavor prod --dart-define=FLAVOR=prod --dart-define=API_BASE_URL=https://YOUR-RAILWAY-URL.up.railway.app --dart-define=GOOGLE_SERVER_CLIENT_ID=YOUR_WEB_CLIENT_ID

# Release Play Store App Bundle (AAB)
flutter build appbundle --release --flavor prod --dart-define=FLAVOR=prod --dart-define=API_BASE_URL=https://YOUR-RAILWAY-URL.up.railway.app --dart-define=GOOGLE_SERVER_CLIENT_ID=YOUR_WEB_CLIENT_ID
```

---

## 5. Run Tests

```powershell
# Backend (Maven + H2 MySQL-mode + Flyway)
cd backend
mvn test

# Flutter
cd app
flutter analyze
flutter test
```
