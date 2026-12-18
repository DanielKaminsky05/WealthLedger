package com.wealthledger.portfolio.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;

/**
 * Ledger entry written when a SELL settles: the realized gain/loss versus the position's
 * average cost at the time of sale.
 */
@Entity
@Table(name = "realized_pnl")
public class RealizedPnl {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "account_id", nullable = false)
    private Account account;

    @Column(nullable = false, length = 12)
    private String symbol;

    @Column(name = "trade_id", nullable = false)
    private Long tradeId;

    @Column(nullable = false)
    private BigDecimal quantity;

    @Column(nullable = false)
    private BigDecimal proceeds;

    @Column(name = "cost_basis", nullable = false)
    private BigDecimal costBasis;

    @Column(name = "realized_pnl", nullable = false)
    private BigDecimal realizedPnl;

    @Column(name = "settled_at", nullable = false)
    private Instant settledAt = Instant.now();

    protected RealizedPnl() {
    }

    public RealizedPnl(Account account, String symbol, Long tradeId, BigDecimal quantity,
                       BigDecimal proceeds, BigDecimal costBasis, BigDecimal realizedPnl) {
        this.account = account;
        this.symbol = symbol;
        this.tradeId = tradeId;
        this.quantity = quantity;
        this.proceeds = proceeds;
        this.costBasis = costBasis;
        this.realizedPnl = realizedPnl;
        this.settledAt = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public Account getAccount() {
        return account;
    }

    public String getSymbol() {
        return symbol;
    }

    public Long getTradeId() {
        return tradeId;
    }

    public BigDecimal getQuantity() {
        return quantity;
    }

    public BigDecimal getProceeds() {
        return proceeds;
    }

    public BigDecimal getCostBasis() {
        return costBasis;
    }

    public BigDecimal getRealizedPnl() {
        return realizedPnl;
    }

    public Instant getSettledAt() {
        return settledAt;
    }
}
