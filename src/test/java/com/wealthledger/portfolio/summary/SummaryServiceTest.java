package com.wealthledger.portfolio.summary;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.wealthledger.portfolio.TestEntities;
import com.wealthledger.portfolio.domain.Account;
import com.wealthledger.portfolio.domain.Advisor;
import com.wealthledger.portfolio.domain.AssetClass;
import com.wealthledger.portfolio.domain.Client;
import com.wealthledger.portfolio.domain.Position;
import com.wealthledger.portfolio.domain.RiskProfile;
import com.wealthledger.portfolio.domain.Security;
import com.wealthledger.portfolio.repository.AccountRepository;
import com.wealthledger.portfolio.repository.ClientRepository;
import com.wealthledger.portfolio.repository.PositionRepository;
import com.wealthledger.portfolio.repository.SecurityRepository;
import com.wealthledger.portfolio.security.AccessGuard;
import com.wealthledger.portfolio.security.CurrentUser;
import com.wealthledger.portfolio.security.UserPrincipal;
import com.wealthledger.portfolio.summary.SummaryDtos.AllocationSlice;
import com.wealthledger.portfolio.summary.SummaryDtos.ClientSummaryResponse;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;

@ExtendWith(MockitoExtension.class)
class SummaryServiceTest {

    private static final Long CLIENT_ID = 10L;
    private static final Long ACCOUNT_ID = 100L;
    private static final String EQ = "EQ";
    private static final String FI = "FI";

    @Mock private ClientRepository clientRepository;
    @Mock private AccountRepository accountRepository;
    @Mock private PositionRepository positionRepository;
    @Mock private SecurityRepository securityRepository;
    @Mock private AccessGuard accessGuard;
    @Mock private CurrentUser currentUser;

    @InjectMocks private SummaryService summaryService;

    private Advisor advisor;
    private UserPrincipal principal;

    @BeforeEach
    void setUp() {
        advisor = TestEntities.advisor(1L, "Adv");
        principal = TestEntities.admin();
    }

    private void stubClient(RiskProfile profile, BigDecimal cash,
                            List<Position> positions) {
        Client client = TestEntities.client(CLIENT_ID, advisor, profile);
        Account account = TestEntities.account(ACCOUNT_ID, client, cash);
        when(clientRepository.findById(CLIENT_ID)).thenReturn(Optional.of(client));
        when(currentUser.require()).thenReturn(principal);
        Page<Account> page = new PageImpl<>(List.of(account));
        when(accountRepository.findByClientId(eq(CLIENT_ID), any(Pageable.class))).thenReturn(page);
        when(positionRepository.findByAccountId(ACCOUNT_ID)).thenReturn(positions);
    }

    private AllocationSlice sliceFor(ClientSummaryResponse response, AssetClass assetClass) {
        return response.allocations().stream()
                .filter(s -> s.assetClass() == assetClass)
                .findFirst().orElseThrow();
    }

    @Test
    void balancedClientComputesActualTargetAndDrift() {
        // equity 60 (1 share @ 60), fixed income 40 (1 share @ 40), cash 0 -> total 100
        // SummaryService never reads Position.getAccount(), so a null account is fine here.
        Position equity = TestEntities.position(1L, null, EQ, new BigDecimal("1"), new BigDecimal("50"));
        Position fixed = TestEntities.position(2L, null, FI, new BigDecimal("1"), new BigDecimal("50"));
        stubClient(RiskProfile.BALANCED, BigDecimal.ZERO, List.of(equity, fixed));
        when(securityRepository.findById(EQ)).thenReturn(Optional.of(
                TestEntities.security(EQ, AssetClass.EQUITY, new BigDecimal("60"))));
        when(securityRepository.findById(FI)).thenReturn(Optional.of(
                TestEntities.security(FI, AssetClass.FIXED_INCOME, new BigDecimal("40"))));

        ClientSummaryResponse response = summaryService.getSummary(CLIENT_ID);

        assertThat(response.totalValue()).isEqualByComparingTo("100");
        assertThat(response.riskProfile()).isEqualTo(RiskProfile.BALANCED);

        AllocationSlice equitySlice = sliceFor(response, AssetClass.EQUITY);
        assertThat(equitySlice.actualPct()).isEqualByComparingTo("60.00");
        assertThat(equitySlice.targetPct()).isEqualByComparingTo("60");
        assertThat(equitySlice.driftPct()).isEqualByComparingTo("0.00");

        AllocationSlice fixedSlice = sliceFor(response, AssetClass.FIXED_INCOME);
        assertThat(fixedSlice.actualPct()).isEqualByComparingTo("40.00");
        assertThat(fixedSlice.targetPct()).isEqualByComparingTo("35");
        assertThat(fixedSlice.driftPct()).isEqualByComparingTo("5.00");

        AllocationSlice cashSlice = sliceFor(response, AssetClass.CASH);
        assertThat(cashSlice.actualPct()).isEqualByComparingTo("0.00");
        assertThat(cashSlice.targetPct()).isEqualByComparingTo("5");
        assertThat(cashSlice.driftPct()).isEqualByComparingTo("-5.00");
    }

    @Test
    void conservativeClientUsesConservativeTargets() {
        Position equity = TestEntities.position(1L, null, EQ, new BigDecimal("1"), new BigDecimal("1"));
        stubClient(RiskProfile.CONSERVATIVE, new BigDecimal("50"), List.of(equity));
        when(securityRepository.findById(EQ)).thenReturn(Optional.of(
                TestEntities.security(EQ, AssetClass.EQUITY, new BigDecimal("50"))));

        ClientSummaryResponse response = summaryService.getSummary(CLIENT_ID);

        // total = 50 cash + 50 equity = 100
        assertThat(response.totalValue()).isEqualByComparingTo("100");
        assertThat(sliceFor(response, AssetClass.EQUITY).targetPct()).isEqualByComparingTo("30");
        assertThat(sliceFor(response, AssetClass.FIXED_INCOME).targetPct()).isEqualByComparingTo("60");
        assertThat(sliceFor(response, AssetClass.CASH).targetPct()).isEqualByComparingTo("10");
        // equity 50/100 = 50% actual, drift 50 - 30 = 20
        assertThat(sliceFor(response, AssetClass.EQUITY).actualPct()).isEqualByComparingTo("50.00");
        assertThat(sliceFor(response, AssetClass.EQUITY).driftPct()).isEqualByComparingTo("20.00");
        assertThat(sliceFor(response, AssetClass.CASH).actualPct()).isEqualByComparingTo("50.00");
        assertThat(sliceFor(response, AssetClass.CASH).driftPct()).isEqualByComparingTo("40.00");
    }

    @Test
    void growthClientUsesGrowthTargets() {
        stubClient(RiskProfile.GROWTH, new BigDecimal("100"), List.of());

        ClientSummaryResponse response = summaryService.getSummary(CLIENT_ID);

        assertThat(sliceFor(response, AssetClass.EQUITY).targetPct()).isEqualByComparingTo("85");
        assertThat(sliceFor(response, AssetClass.FIXED_INCOME).targetPct()).isEqualByComparingTo("10");
        assertThat(sliceFor(response, AssetClass.CASH).targetPct()).isEqualByComparingTo("5");
    }

    @Test
    void allCashClientHasFullCashAllocation() {
        stubClient(RiskProfile.BALANCED, new BigDecimal("1000"), List.of());

        ClientSummaryResponse response = summaryService.getSummary(CLIENT_ID);

        assertThat(response.totalValue()).isEqualByComparingTo("1000");
        AllocationSlice cash = sliceFor(response, AssetClass.CASH);
        assertThat(cash.marketValue()).isEqualByComparingTo("1000");
        assertThat(cash.actualPct()).isEqualByComparingTo("100.00");
        assertThat(sliceFor(response, AssetClass.EQUITY).actualPct()).isEqualByComparingTo("0.00");
        assertThat(sliceFor(response, AssetClass.FIXED_INCOME).actualPct()).isEqualByComparingTo("0.00");
    }

    @Test
    void zeroTotalValueYieldsZeroActualPct() {
        stubClient(RiskProfile.BALANCED, BigDecimal.ZERO, List.of());

        ClientSummaryResponse response = summaryService.getSummary(CLIENT_ID);

        assertThat(response.totalValue()).isEqualByComparingTo("0");
        assertThat(sliceFor(response, AssetClass.EQUITY).actualPct()).isEqualByComparingTo("0");
        assertThat(sliceFor(response, AssetClass.CASH).actualPct()).isEqualByComparingTo("0");
        // drift = 0 - target
        assertThat(sliceFor(response, AssetClass.CASH).driftPct()).isEqualByComparingTo("-5");
    }

    @Test
    void getSummaryChecksClientAccess() {
        Client client = TestEntities.client(CLIENT_ID, advisor, RiskProfile.BALANCED);
        Account account = TestEntities.account(ACCOUNT_ID, client, new BigDecimal("100"));
        when(clientRepository.findById(CLIENT_ID)).thenReturn(Optional.of(client));
        when(currentUser.require()).thenReturn(principal);
        when(accountRepository.findByClientId(eq(CLIENT_ID), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(account)));
        when(positionRepository.findByAccountId(ACCOUNT_ID)).thenReturn(List.of());

        summaryService.getSummary(CLIENT_ID);

        verify(accessGuard).checkClientAccess(client, principal);
    }

    @Test
    void positionWithMissingSecurityFallsBackToCashAndAvgCost() {
        Position orphan = TestEntities.position(1L, null, "GONE",
                new BigDecimal("2"), new BigDecimal("25"));
        stubClient(RiskProfile.BALANCED, BigDecimal.ZERO, List.of(orphan));
        when(securityRepository.findById("GONE")).thenReturn(Optional.empty());

        ClientSummaryResponse response = summaryService.getSummary(CLIENT_ID);

        // falls back to CASH bucket at avgCost: 2 * 25 = 50
        assertThat(response.totalValue()).isEqualByComparingTo("50");
        assertThat(sliceFor(response, AssetClass.CASH).marketValue()).isEqualByComparingTo("50");
    }
}
