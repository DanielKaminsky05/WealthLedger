package com.wealthledger.portfolio.securities;

import com.wealthledger.portfolio.domain.AssetClass;
import com.wealthledger.portfolio.domain.Security;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import java.math.BigDecimal;
import java.time.LocalDate;

/** Request/response DTOs for the security endpoints. */
public final class SecurityDtos {

    private SecurityDtos() {
    }

    public record SecurityRequest(
            @NotBlank String symbol,
            @NotBlank String name,
            @NotNull AssetClass assetClass,
            @NotNull @PositiveOrZero BigDecimal lastPrice,
            @NotNull LocalDate priceDate) {
    }

    public record SecurityResponse(
            String symbol,
            String name,
            AssetClass assetClass,
            BigDecimal lastPrice,
            LocalDate priceDate) {
        public static SecurityResponse from(Security security) {
            return new SecurityResponse(
                    security.getSymbol(),
                    security.getName(),
                    security.getAssetClass(),
                    security.getLastPrice(),
                    security.getPriceDate());
        }
    }
}
