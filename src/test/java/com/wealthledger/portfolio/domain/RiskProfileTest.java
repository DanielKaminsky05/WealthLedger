package com.wealthledger.portfolio.domain;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class RiskProfileTest {

    @Test
    void targetsSumTo100ForEveryProfile() {
        for (RiskProfile profile : RiskProfile.values()) {
            int sum = profile.getEquityTarget()
                    + profile.getFixedIncomeTarget()
                    + profile.getCashTarget();
            assertThat(sum)
                    .as("targets for %s sum to 100", profile)
                    .isEqualTo(100);
        }
    }

    @Test
    void conservativeHasDocumentedTargets() {
        assertThat(RiskProfile.CONSERVATIVE.targetFor(AssetClass.EQUITY)).isEqualByComparingTo("30");
        assertThat(RiskProfile.CONSERVATIVE.targetFor(AssetClass.FIXED_INCOME)).isEqualByComparingTo("60");
        assertThat(RiskProfile.CONSERVATIVE.targetFor(AssetClass.CASH)).isEqualByComparingTo("10");
    }

    @Test
    void balancedHasDocumentedTargets() {
        assertThat(RiskProfile.BALANCED.targetFor(AssetClass.EQUITY)).isEqualByComparingTo("60");
        assertThat(RiskProfile.BALANCED.targetFor(AssetClass.FIXED_INCOME)).isEqualByComparingTo("35");
        assertThat(RiskProfile.BALANCED.targetFor(AssetClass.CASH)).isEqualByComparingTo("5");
    }

    @Test
    void growthHasDocumentedTargets() {
        assertThat(RiskProfile.GROWTH.targetFor(AssetClass.EQUITY)).isEqualByComparingTo("85");
        assertThat(RiskProfile.GROWTH.targetFor(AssetClass.FIXED_INCOME)).isEqualByComparingTo("10");
        assertThat(RiskProfile.GROWTH.targetFor(AssetClass.CASH)).isEqualByComparingTo("5");
    }
}
