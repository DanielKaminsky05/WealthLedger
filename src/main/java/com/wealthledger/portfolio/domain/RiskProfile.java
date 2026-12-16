package com.wealthledger.portfolio.domain;

import java.math.BigDecimal;

/**
 * Risk profiles with their target asset-class allocation (equity / fixed income / cash),
 * expressed as percentages that sum to 100.
 */
public enum RiskProfile {
    CONSERVATIVE(30, 60, 10),
    BALANCED(60, 35, 5),
    GROWTH(85, 10, 5);

    private final int equityTarget;
    private final int fixedIncomeTarget;
    private final int cashTarget;

    RiskProfile(int equityTarget, int fixedIncomeTarget, int cashTarget) {
        this.equityTarget = equityTarget;
        this.fixedIncomeTarget = fixedIncomeTarget;
        this.cashTarget = cashTarget;
    }

    public BigDecimal targetFor(AssetClass assetClass) {
        return switch (assetClass) {
            case EQUITY -> BigDecimal.valueOf(equityTarget);
            case FIXED_INCOME -> BigDecimal.valueOf(fixedIncomeTarget);
            case CASH -> BigDecimal.valueOf(cashTarget);
        };
    }

    public int getEquityTarget() {
        return equityTarget;
    }

    public int getFixedIncomeTarget() {
        return fixedIncomeTarget;
    }

    public int getCashTarget() {
        return cashTarget;
    }
}
