package com.wealthledger.portfolio.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.math.BigDecimal;

@Entity
@Table(name = "position", uniqueConstraints =
        @UniqueConstraint(name = "uq_position_account_symbol", columnNames = {"account_id", "symbol"}))
public class Position {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "account_id", nullable = false)
    private Account account;

    @Column(nullable = false, length = 12)
    private String symbol;

    @Column(nullable = false)
    private BigDecimal quantity;

    @Column(name = "avg_cost", nullable = false)
    private BigDecimal avgCost;

    protected Position() {
    }

    public Position(Account account, String symbol, BigDecimal quantity, BigDecimal avgCost) {
        this.account = account;
        this.symbol = symbol;
        this.quantity = quantity;
        this.avgCost = avgCost;
    }

    public BigDecimal costBasis() {
        return quantity.multiply(avgCost);
    }

    public Long getId() {
        return id;
    }

    public Account getAccount() {
        return account;
    }

    public void setAccount(Account account) {
        this.account = account;
    }

    public String getSymbol() {
        return symbol;
    }

    public void setSymbol(String symbol) {
        this.symbol = symbol;
    }

    public BigDecimal getQuantity() {
        return quantity;
    }

    public void setQuantity(BigDecimal quantity) {
        this.quantity = quantity;
    }

    public BigDecimal getAvgCost() {
        return avgCost;
    }

    public void setAvgCost(BigDecimal avgCost) {
        this.avgCost = avgCost;
    }
}
