package com.wealthledger.portfolio.position;

import com.wealthledger.portfolio.domain.Account;
import com.wealthledger.portfolio.domain.Position;
import com.wealthledger.portfolio.domain.Security;
import com.wealthledger.portfolio.error.NotFoundException;
import com.wealthledger.portfolio.position.PositionDtos.PositionResponse;
import com.wealthledger.portfolio.repository.AccountRepository;
import com.wealthledger.portfolio.repository.PositionRepository;
import com.wealthledger.portfolio.repository.SecurityRepository;
import com.wealthledger.portfolio.security.AccessGuard;
import com.wealthledger.portfolio.security.CurrentUser;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Computes a priced view of an account's {@link Position}s: market value, unrealized P&amp;L,
 * and each holding's share of total account value.
 */
@Service
public class PositionService {

    private static final int MONEY_SCALE = 4;
    private static final int PCT_SCALE = 2;
    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);

    private final AccountRepository accountRepository;
    private final PositionRepository positionRepository;
    private final SecurityRepository securityRepository;
    private final AccessGuard accessGuard;
    private final CurrentUser currentUser;

    public PositionService(
            AccountRepository accountRepository,
            PositionRepository positionRepository,
            SecurityRepository securityRepository,
            AccessGuard accessGuard,
            CurrentUser currentUser) {
        this.accountRepository = accountRepository;
        this.positionRepository = positionRepository;
        this.securityRepository = securityRepository;
        this.accessGuard = accessGuard;
        this.currentUser = currentUser;
    }

    @Transactional(readOnly = true)
    public List<PositionResponse> getPositions(Long accountId) {
        Account account = accountRepository.findById(accountId)
                .orElseThrow(() -> NotFoundException.of("Account", accountId));
        accessGuard.checkAccountAccess(account, currentUser.require());

        List<Position> positions = positionRepository.findByAccountId(accountId);

        // First pass: price each position and compute total account value.
        List<BigDecimal> marketValues = new ArrayList<>(positions.size());
        BigDecimal totalAccountValue = account.getCashBalance();
        for (Position position : positions) {
            BigDecimal lastPrice = securityRepository.findById(position.getSymbol())
                    .map(Security::getLastPrice)
                    .orElse(position.getAvgCost());
            BigDecimal marketValue = position.getQuantity().multiply(lastPrice)
                    .setScale(MONEY_SCALE, RoundingMode.HALF_UP);
            marketValues.add(marketValue);
            totalAccountValue = totalAccountValue.add(marketValue);
        }

        // Second pass: build responses with each holding's share of total account value.
        List<PositionResponse> responses = new ArrayList<>(positions.size());
        boolean positiveTotal = totalAccountValue.compareTo(BigDecimal.ZERO) > 0;
        for (int i = 0; i < positions.size(); i++) {
            Position position = positions.get(i);
            BigDecimal lastPrice = securityRepository.findById(position.getSymbol())
                    .map(Security::getLastPrice)
                    .orElse(position.getAvgCost());
            BigDecimal marketValue = marketValues.get(i);
            BigDecimal unrealizedPnl = marketValue.subtract(position.costBasis());
            BigDecimal pctOfAccount = positiveTotal
                    ? marketValue.multiply(HUNDRED)
                            .divide(totalAccountValue, PCT_SCALE, RoundingMode.HALF_UP)
                    : BigDecimal.ZERO;
            responses.add(new PositionResponse(
                    position.getSymbol(),
                    position.getQuantity(),
                    position.getAvgCost(),
                    lastPrice,
                    marketValue,
                    unrealizedPnl,
                    pctOfAccount));
        }
        return responses;
    }
}
