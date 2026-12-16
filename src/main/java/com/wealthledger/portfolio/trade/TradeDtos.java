package com.wealthledger.portfolio.trade;

import com.wealthledger.portfolio.domain.Trade;
import com.wealthledger.portfolio.domain.TradeSide;
import com.wealthledger.portfolio.domain.TradeStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import java.math.BigDecimal;
import java.time.LocalDate;

/** Request/response DTOs for the trade endpoints. */
public final class TradeDtos {

    private TradeDtos() {
    }

    public record TradeRequest(
            @NotBlank String symbol,
            @NotNull TradeSide side,
            @NotNull @Positive BigDecimal quantity,
            @NotNull @PositiveOrZero BigDecimal price,
            @NotNull LocalDate tradeDate) {
    }

    public record TradeResponse(
            Long id,
            Long accountId,
            String symbol,
            TradeSide side,
            BigDecimal quantity,
            BigDecimal price,
            LocalDate tradeDate,
            TradeStatus status) {
        public static TradeResponse from(Trade trade) {
            return new TradeResponse(
                    trade.getId(),
                    trade.getAccount().getId(),
                    trade.getSymbol(),
                    trade.getSide(),
                    trade.getQuantity(),
                    trade.getPrice(),
                    trade.getTradeDate(),
                    trade.getStatus());
        }
    }
}
