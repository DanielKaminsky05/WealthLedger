package com.wealthledger.portfolio.realizedpnl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.wealthledger.portfolio.TestEntities;
import com.wealthledger.portfolio.domain.Account;
import com.wealthledger.portfolio.domain.Advisor;
import com.wealthledger.portfolio.domain.Client;
import com.wealthledger.portfolio.domain.RealizedPnl;
import com.wealthledger.portfolio.domain.RiskProfile;
import com.wealthledger.portfolio.error.NotFoundException;
import com.wealthledger.portfolio.realizedpnl.RealizedPnlDtos.AccountRealizedPnlResponse;
import com.wealthledger.portfolio.repository.AccountRepository;
import com.wealthledger.portfolio.repository.RealizedPnlRepository;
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
class RealizedPnlServiceTest {

    private static final Long ACCOUNT_ID = 100L;

    @Mock private AccountRepository accountRepository;
    @Mock private RealizedPnlRepository realizedPnlRepository;
    @Mock private AccessGuard accessGuard;
    @Mock private CurrentUser currentUser;

    @InjectMocks private RealizedPnlService realizedPnlService;

    private Account account;

    @BeforeEach
    void setUp() {
        Advisor advisor = TestEntities.advisor(1L, "Adv");
        Client client = TestEntities.client(10L, advisor, RiskProfile.BALANCED);
        account = TestEntities.account(ACCOUNT_ID, client, new BigDecimal("10000"));
    }

    private RealizedPnl pnl(String symbol, Long tradeId, String quantity, String proceeds,
                            String costBasis, String realizedPnl) {
        return new RealizedPnl(account, symbol, tradeId, new BigDecimal(quantity),
                new BigDecimal(proceeds), new BigDecimal(costBasis), new BigDecimal(realizedPnl));
    }

    @Test
    void getForAccountSumsRealizedPnlAndMapsEntries() {
        when(accountRepository.findById(ACCOUNT_ID)).thenReturn(Optional.of(account));
        when(currentUser.require()).thenReturn(mockPrincipal());
        List<RealizedPnl> ledger = List.of(
                pnl("RY", 1L, "10", "1700", "1600", "100"),
                pnl("TD", 2L, "5", "400", "350", "50"));
        when(realizedPnlRepository.findByAccountIdOrderBySettledAtDesc(ACCOUNT_ID))
                .thenReturn(ledger);

        AccountRealizedPnlResponse response = realizedPnlService.getForAccount(ACCOUNT_ID);

        assertThat(response.accountId()).isEqualTo(ACCOUNT_ID);
        assertThat(response.entries()).hasSize(2);
        assertThat(response.totalRealizedPnl()).isEqualByComparingTo("150");
        assertThat(response.entries().get(0).symbol()).isEqualTo("RY");
        assertThat(response.entries().get(0).realizedPnl()).isEqualByComparingTo("100");
        assertThat(response.entries().get(1).symbol()).isEqualTo("TD");
    }

    @Test
    void getForAccountThrowsNotFoundWhenAccountMissing() {
        when(accountRepository.findById(ACCOUNT_ID)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> realizedPnlService.getForAccount(ACCOUNT_ID));
    }

    @Test
    void getForAccountChecksAccountAccess() {
        UserPrincipal principal = mockPrincipal();
        when(accountRepository.findById(ACCOUNT_ID)).thenReturn(Optional.of(account));
        when(currentUser.require()).thenReturn(principal);
        when(realizedPnlRepository.findByAccountIdOrderBySettledAtDesc(ACCOUNT_ID))
                .thenReturn(List.of());

        realizedPnlService.getForAccount(ACCOUNT_ID);

        verify(accessGuard).checkAccountAccess(account, principal);
    }

    private UserPrincipal mockPrincipal() {
        return org.mockito.Mockito.mock(UserPrincipal.class);
    }
}
