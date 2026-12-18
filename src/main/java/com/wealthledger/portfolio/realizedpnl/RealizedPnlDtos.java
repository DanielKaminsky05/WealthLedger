package com.wealthledger.portfolio.realizedpnl;

import com.wealthledger.portfolio.domain.RealizedPnl;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public final class RealizedPnlDtos {

    private RealizedPnlDtos() {
    }

    public record RealizedPnlResponse(
            Long id,
            String symbol,
            Long tradeId,
            BigDecimal quantity,
            BigDecimal proceeds,
            BigDecimal costBasis,
            BigDecimal realizedPnl,
            Instant settledAt) {

        public static RealizedPnlResponse from(RealizedPnl r) {
            return new RealizedPnlResponse(r.getId(), r.getSymbol(), r.getTradeId(), r.getQuantity(),
                    r.getProceeds(), r.getCostBasis(), r.getRealizedPnl(), r.getSettledAt());
        }
    }

    public record AccountRealizedPnlResponse(
            Long accountId,
            BigDecimal totalRealizedPnl,
            List<RealizedPnlResponse> entries) {
    }
}
