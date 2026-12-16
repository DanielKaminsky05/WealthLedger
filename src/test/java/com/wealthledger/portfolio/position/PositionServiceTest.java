package com.wealthledger.portfolio.position;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.wealthledger.portfolio.TestEntities;
import com.wealthledger.portfolio.domain.Account;
import com.wealthledger.portfolio.domain.Advisor;
import com.wealthledger.portfolio.domain.AssetClass;
import com.wealthledger.portfolio.domain.Client;
import com.wealthledger.portfolio.domain.Position;
import com.wealthledger.portfolio.domain.RiskProfile;
import com.wealthledger.portfolio.error.NotFoundException;
import com.wealthledger.portfolio.position.PositionDtos.PositionResponse;
import com.wealthledger.portfolio.repository.AccountRepository;
import com.wealthledger.portfolio.repository.PositionRepository;
import com.wealthledger.portfolio.repository.SecurityRepository;
import com.wealthledger.portfolio.security.AccessGuard;
import com.wealthledger.portfolio.security.CurrentUser;
import com.wealthledger.portfolio.security.UserPrincipal;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class PositionServiceTest {

    private static final Long ACCOUNT_ID = 100L;

    @Mock private AccountRepository accountRepository;
    @Mock private PositionRepository positionRepository;
    @Mock private SecurityRepository securityRepository;
    @Mock private AccessGuard accessGuard;
    @Mock private CurrentUser currentUser;

    @InjectMocks private PositionService positionService;

    private Account account;
    private UserPrincipal principal;

    @BeforeEach
    void setUp() {
        Advisor advisor = TestEntities.advisor(1L, "Adv");
        Client client = TestEntities.client(10L, advisor, RiskProfile.BALANCED);
        account = TestEntities.account(ACCOUNT_ID, client, BigDecimal.ZERO);
        principal = TestEntities.admin();
    }

    private PositionResponse only(List<PositionResponse> responses) {
        assertThat(responses).hasSize(1);
        return responses.get(0);
    }

    @Test
    void computesMarketValueUnrealizedPnlAndPctOfAccount() {
        account.setCashBalance(new BigDecimal("100")); // cash part of total
        when(accountRepository.findById(ACCOUNT_ID)).thenReturn(Optional.of(account));
        when(currentUser.require()).thenReturn(principal);
        // qty 10 @ avg 30, last price 40
        Position position = TestEntities.position(1L, account, "ABC",
                new BigDecimal("10"), new BigDecimal("30"));
        when(positionRepository.findByAccountId(ACCOUNT_ID)).thenReturn(List.of(position));
        when(securityRepository.findById("ABC")).thenReturn(Optional.of(
                TestEntities.security("ABC", AssetClass.EQUITY, new BigDecimal("40"))));

        PositionResponse r = only(positionService.getPositions(ACCOUNT_ID));

        // marketValue = 10 * 40 = 400
        assertThat(r.marketValue()).isEqualByComparingTo("400.0000");
        // unrealizedPnl = 400 - (10*30=300) = 100
        assertThat(r.unrealizedPnl()).isEqualByComparingTo("100");
        assertThat(r.lastPrice()).isEqualByComparingTo("40");
        // pctOfAccount = 400 / (100 cash + 400) * 100 = 80.00
        assertThat(r.pctOfAccount()).isEqualByComparingTo("80.00");
    }

    @Test
    void pctIsZeroWhenTotalAccountValueIsZero() {
        account.setCashBalance(BigDecimal.ZERO);
        when(accountRepository.findById(ACCOUNT_ID)).thenReturn(Optional.of(account));
        when(currentUser.require()).thenReturn(principal);
        Position position = TestEntities.position(1L, account, "ABC",
                BigDecimal.ZERO, new BigDecimal("30"));
        when(positionRepository.findByAccountId(ACCOUNT_ID)).thenReturn(List.of(position));
        when(securityRepository.findById("ABC")).thenReturn(Optional.of(
                TestEntities.security("ABC", AssetClass.EQUITY, new BigDecimal("40"))));

        PositionResponse r = only(positionService.getPositions(ACCOUNT_ID));

        assertThat(r.marketValue()).isEqualByComparingTo("0");
        assertThat(r.pctOfAccount()).isEqualByComparingTo("0");
    }

    @Test
    void missingSecurityFallsBackToAvgCostAsLastPrice() {
        account.setCashBalance(BigDecimal.ZERO);
        when(accountRepository.findById(ACCOUNT_ID)).thenReturn(Optional.of(account));
        when(currentUser.require()).thenReturn(principal);
        Position position = TestEntities.position(1L, account, "GONE",
                new BigDecimal("5"), new BigDecimal("20"));
        when(positionRepository.findByAccountId(ACCOUNT_ID)).thenReturn(List.of(position));
        when(securityRepository.findById("GONE")).thenReturn(Optional.empty());

        PositionResponse r = only(positionService.getPositions(ACCOUNT_ID));

        // lastPrice falls back to avgCost 20, marketValue = 5 * 20 = 100
        assertThat(r.lastPrice()).isEqualByComparingTo("20");
        assertThat(r.marketValue()).isEqualByComparingTo("100.0000");
        // unrealizedPnl = 100 - (5*20=100) = 0
        assertThat(r.unrealizedPnl()).isEqualByComparingTo("0");
        // sole holding, total = 100 -> 100%
        assertThat(r.pctOfAccount()).isEqualByComparingTo("100.00");
    }

    @Test
    void checksAccountAccess() {
        when(accountRepository.findById(ACCOUNT_ID)).thenReturn(Optional.of(account));
        when(currentUser.require()).thenReturn(principal);
        when(positionRepository.findByAccountId(ACCOUNT_ID)).thenReturn(List.of());

        positionService.getPositions(ACCOUNT_ID);

        verify(accessGuard).checkAccountAccess(account, principal);
    }

    @Test
    void throwsNotFoundWhenAccountMissing() {
        when(accountRepository.findById(ACCOUNT_ID)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> positionService.getPositions(ACCOUNT_ID));

        verify(accessGuard, org.mockito.Mockito.never()).checkAccountAccess(any(), any());
    }
}
