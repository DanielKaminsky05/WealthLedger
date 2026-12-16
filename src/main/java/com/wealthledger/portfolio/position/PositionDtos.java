package com.wealthledger.portfolio.position;

import java.math.BigDecimal;

/** Response DTOs for the position endpoints. */
public final class PositionDtos {

    private PositionDtos() {
    }

    public record PositionResponse(
            String symbol,
            BigDecimal quantity,
            BigDecimal avgCost,
            BigDecimal lastPrice,
            BigDecimal marketValue,
            BigDecimal unrealizedPnl,
            BigDecimal pctOfAccount) {
    }
}
