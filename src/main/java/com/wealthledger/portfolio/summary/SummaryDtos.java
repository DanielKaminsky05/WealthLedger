package com.wealthledger.portfolio.summary;

import com.wealthledger.portfolio.domain.AssetClass;
import com.wealthledger.portfolio.domain.RiskProfile;
import java.math.BigDecimal;
import java.util.List;

/** Response DTOs for the client summary endpoint. */
public final class SummaryDtos {

    private SummaryDtos() {
    }

    public record AllocationSlice(
            AssetClass assetClass,
            BigDecimal marketValue,
            BigDecimal actualPct,
            BigDecimal targetPct,
            BigDecimal driftPct) {
    }

    public record ClientSummaryResponse(
            Long clientId,
            String clientName,
            RiskProfile riskProfile,
            BigDecimal totalValue,
            List<AllocationSlice> allocations) {
    }
}
