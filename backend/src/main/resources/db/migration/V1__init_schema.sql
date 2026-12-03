-- V1__init_schema.sql: Creates core TradeWise tables in UTC with DECIMAL(19,4) for all monetary fields.
-- Executed automatically by Flyway on application startup.

CREATE TABLE users (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    email VARCHAR(255) NOT NULL,
    password_hash VARCHAR(255) NULL,
    full_name VARCHAR(120) NOT NULL,
    avatar_url VARCHAR(500) NULL,
    auth_provider VARCHAR(20) NOT NULL,
    google_sub VARCHAR(255) NULL,
    created_at TIMESTAMP(6) NOT NULL,
    updated_at TIMESTAMP(6) NOT NULL,
    CONSTRAINT uk_users_email UNIQUE (email),
    CONSTRAINT uk_users_google_sub UNIQUE (google_sub)
);

CREATE TABLE accounts (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    cash_balance DECIMAL(19,4) NOT NULL DEFAULT 1000000.0000,
    initial_capital DECIMAL(19,4) NOT NULL DEFAULT 1000000.0000,
    created_at TIMESTAMP(6) NOT NULL,
    updated_at TIMESTAMP(6) NOT NULL,
    CONSTRAINT uk_accounts_user_id UNIQUE (user_id),
    CONSTRAINT fk_accounts_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
);

CREATE TABLE holdings (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    symbol VARCHAR(30) NOT NULL,
    instrument_key VARCHAR(60) NOT NULL,
    quantity INT NOT NULL,
    avg_price DECIMAL(19,4) NOT NULL,
    updated_at TIMESTAMP(6) NOT NULL,
    CONSTRAINT uk_holdings_user_symbol UNIQUE (user_id, symbol),
    CONSTRAINT fk_holdings_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
);

CREATE TABLE orders (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    symbol VARCHAR(30) NOT NULL,
    instrument_key VARCHAR(60) NOT NULL,
    side VARCHAR(10) NOT NULL,
    quantity INT NOT NULL,
    fill_price DECIMAL(19,4) NOT NULL,
    gross_amount DECIMAL(19,4) NOT NULL,
    brokerage DECIMAL(19,4) NOT NULL,
    stt DECIMAL(19,4) NOT NULL,
    exchange_charges DECIMAL(19,4) NOT NULL,
    gst DECIMAL(19,4) NOT NULL,
    total_charges DECIMAL(19,4) NOT NULL,
    net_amount DECIMAL(19,4) NOT NULL,
    realized_pnl DECIMAL(19,4) NULL,
    status VARCHAR(20) NOT NULL,
    created_at TIMESTAMP(6) NOT NULL,
    CONSTRAINT fk_orders_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
);

CREATE INDEX idx_orders_user_created ON orders (user_id, created_at);

CREATE TABLE watchlist (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    symbol VARCHAR(30) NOT NULL,
    created_at TIMESTAMP(6) NOT NULL,
    CONSTRAINT uk_watchlist_user_symbol UNIQUE (user_id, symbol),
    CONSTRAINT fk_watchlist_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
);

CREATE TABLE portfolio_snapshots (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    snapshot_date DATE NOT NULL,
    cash_balance DECIMAL(19,4) NOT NULL,
    holdings_value DECIMAL(19,4) NOT NULL,
    net_worth DECIMAL(19,4) NOT NULL,
    created_at TIMESTAMP(6) NOT NULL,
    CONSTRAINT uk_snapshots_user_date UNIQUE (user_id, snapshot_date),
    CONSTRAINT fk_snapshots_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
);

CREATE TABLE stock_sector_map (
    symbol VARCHAR(30) PRIMARY KEY,
    company_name VARCHAR(150) NOT NULL,
    sector VARCHAR(80) NOT NULL,
    isin VARCHAR(20) NOT NULL
);
