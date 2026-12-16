package com.wealthledger.portfolio.summary;

import com.wealthledger.portfolio.domain.Account;
import com.wealthledger.portfolio.domain.AssetClass;
import com.wealthledger.portfolio.domain.Client;
import com.wealthledger.portfolio.domain.Position;
import com.wealthledger.portfolio.domain.Security;
import com.wealthledger.portfolio.error.NotFoundException;
import com.wealthledger.portfolio.repository.AccountRepository;
import com.wealthledger.portfolio.repository.ClientRepository;
import com.wealthledger.portfolio.repository.PositionRepository;
import com.wealthledger.portfolio.repository.SecurityRepository;
import com.wealthledger.portfolio.security.AccessGuard;
import com.wealthledger.portfolio.security.CurrentUser;
import com.wealthledger.portfolio.summary.SummaryDtos.AllocationSlice;
import com.wealthledger.portfolio.summary.SummaryDtos.ClientSummaryResponse;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Aggregates a client's accounts into an asset-class allocation and compares it against
 * the client's risk-profile targets (drift).
 */
@Service
public class SummaryService {

    private static final int PCT_SCALE = 2;
    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);

    private final ClientRepository clientRepository;
    private final AccountRepository accountRepository;
    private final PositionRepository positionRepository;
    private final SecurityRepository securityRepository;
    private final AccessGuard accessGuard;
    private final CurrentUser currentUser;

    public SummaryService(
            ClientRepository clientRepository,
            AccountRepository accountRepository,
            PositionRepository positionRepository,
            SecurityRepository securityRepository,
            AccessGuard accessGuard,
            CurrentUser currentUser) {
        this.clientRepository = clientRepository;
        this.accountRepository = accountRepository;
        this.positionRepository = positionRepository;
        this.securityRepository = securityRepository;
        this.accessGuard = accessGuard;
        this.currentUser = currentUser;
    }

    @Transactional(readOnly = true)
    public ClientSummaryResponse getSummary(Long clientId) {
        Client client = clientRepository.findById(clientId)
                .orElseThrow(() -> NotFoundException.of("Client", clientId));
        accessGuard.checkClientAccess(client, currentUser.require());

        Map<AssetClass, BigDecimal> buckets = new EnumMap<>(AssetClass.class);
        for (AssetClass assetClass : AssetClass.values()) {
            buckets.put(assetClass, BigDecimal.ZERO);
        }

        List<Account> accounts =
                accountRepository.findByClientId(clientId, Pageable.unpaged()).getContent();
        for (Account account : accounts) {
            buckets.merge(AssetClass.CASH, account.getCashBalance(), BigDecimal::add);
            for (Position position : positionRepository.findByAccountId(account.getId())) {
                Security security = securityRepository.findById(position.getSymbol()).orElse(null);
                AssetClass assetClass = security != null ? security.getAssetClass() : AssetClass.CASH;
                BigDecimal lastPrice = security != null ? security.getLastPrice() : position.getAvgCost();
                BigDecimal marketValue = position.getQuantity().multiply(lastPrice);
                buckets.merge(assetClass, marketValue, BigDecimal::add);
            }
        }

        BigDecimal totalValue = buckets.values().stream()
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        boolean positiveTotal = totalValue.compareTo(BigDecimal.ZERO) > 0;

        List<AllocationSlice> allocations = new ArrayList<>(3);
        for (AssetClass assetClass : List.of(AssetClass.EQUITY, AssetClass.FIXED_INCOME, AssetClass.CASH)) {
            BigDecimal marketValue = buckets.get(assetClass);
            BigDecimal actualPct = positiveTotal
                    ? marketValue.multiply(HUNDRED).divide(totalValue, PCT_SCALE, RoundingMode.HALF_UP)
                    : BigDecimal.ZERO;
            BigDecimal targetPct = client.getRiskProfile().targetFor(assetClass);
            BigDecimal driftPct = actualPct.subtract(targetPct);
            allocations.add(new AllocationSlice(assetClass, marketValue, actualPct, targetPct, driftPct));
        }

        return new ClientSummaryResponse(
                client.getId(),
                client.getName(),
                client.getRiskProfile(),
                totalValue,
                allocations);
    }
}
