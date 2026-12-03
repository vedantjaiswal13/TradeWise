// JPA entity mapping the portfolio_snapshots table for daily net worth history; written by SnapshotJob and read by PortfolioService.
package com.yourname.tradewise.model.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "portfolio_snapshots", uniqueConstraints = @UniqueConstraint(columnNames = {"user_id", "snapshot_date"}))
public class PortfolioSnapshot {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "snapshot_date", nullable = false)
    private LocalDate snapshotDate;

    @Column(name = "cash_balance", nullable = false, precision = 19, scale = 4)
    private BigDecimal cashBalance;

    @Column(name = "holdings_value", nullable = false, precision = 19, scale = 4)
    private BigDecimal holdingsValue;

    @Column(name = "net_worth", nullable = false, precision = 19, scale = 4)
    private BigDecimal netWorth;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @PrePersist
    void onCreate() {
        this.createdAt = Instant.now();
    }

    public Long getId() { return id; }
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public LocalDate getSnapshotDate() { return snapshotDate; }
    public void setSnapshotDate(LocalDate snapshotDate) { this.snapshotDate = snapshotDate; }
    public BigDecimal getCashBalance() { return cashBalance; }
    public void setCashBalance(BigDecimal cashBalance) { this.cashBalance = cashBalance; }
    public BigDecimal getHoldingsValue() { return holdingsValue; }
    public void setHoldingsValue(BigDecimal holdingsValue) { this.holdingsValue = holdingsValue; }
    public BigDecimal getNetWorth() { return netWorth; }
    public void setNetWorth(BigDecimal netWorth) { this.netWorth = netWorth; }
    public Instant getCreatedAt() { return createdAt; }
}
