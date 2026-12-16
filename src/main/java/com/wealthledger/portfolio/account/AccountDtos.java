package com.wealthledger.portfolio.account;

import com.wealthledger.portfolio.domain.Account;
import com.wealthledger.portfolio.domain.AccountType;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import java.math.BigDecimal;

/** Request/response DTOs for the account endpoints. */
public final class AccountDtos {

    private AccountDtos() {
    }

    public record AccountRequest(
            @NotNull Long clientId,
            @NotNull AccountType type,
            @NotNull @PositiveOrZero BigDecimal cashBalance) {
    }

    public record AccountResponse(
            Long id,
            Long clientId,
            String clientName,
            AccountType type,
            BigDecimal cashBalance) {
        public static AccountResponse from(Account account) {
            return new AccountResponse(
                    account.getId(),
                    account.getClient().getId(),
                    account.getClient().getName(),
                    account.getType(),
                    account.getCashBalance());
        }
    }
}
