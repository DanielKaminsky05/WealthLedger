package com.wealthledger.portfolio.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.wealthledger.portfolio.TestEntities;
import com.wealthledger.portfolio.domain.Account;
import com.wealthledger.portfolio.domain.Advisor;
import com.wealthledger.portfolio.domain.Client;
import com.wealthledger.portfolio.domain.RiskProfile;
import com.wealthledger.portfolio.error.ForbiddenException;
import java.math.BigDecimal;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class AccessGuardTest {

    private AccessGuard guard;

    private Advisor advisorA;
    private Advisor advisorB;
    private Client clientOfA;
    private Client clientOfB;

    @BeforeEach
    void setUp() {
        guard = new AccessGuard();
        advisorA = TestEntities.advisor(1L, "AdvA");
        advisorB = TestEntities.advisor(2L, "AdvB");
        clientOfA = TestEntities.client(10L, advisorA, RiskProfile.BALANCED);
        clientOfB = TestEntities.client(20L, advisorB, RiskProfile.GROWTH);
    }

    // --- advisorScope ---------------------------------------------------------------------

    @Test
    void advisorScopeReturnsNullForAdmin() {
        assertThat(guard.advisorScope(TestEntities.admin())).isNull();
    }

    @Test
    void advisorScopeReturnsAdvisorIdForAdvisor() {
        assertThat(guard.advisorScope(TestEntities.advisorPrincipal(1L))).isEqualTo(1L);
    }

    @Test
    void advisorScopeThrowsForbiddenForClient() {
        assertThrows(ForbiddenException.class,
                () -> guard.advisorScope(TestEntities.clientPrincipal(10L)));
    }

    // --- checkClientAccess ----------------------------------------------------------------

    @Test
    void adminCanAccessAnyClient() {
        assertDoesNotThrow(() -> guard.checkClientAccess(clientOfA, TestEntities.admin()));
        assertDoesNotThrow(() -> guard.checkClientAccess(clientOfB, TestEntities.admin()));
    }

    @Test
    void advisorCanAccessOwnClient() {
        assertDoesNotThrow(() ->
                guard.checkClientAccess(clientOfA, TestEntities.advisorPrincipal(1L)));
    }

    @Test
    void advisorCannotAccessAnotherAdvisorsClient() {
        assertThrows(ForbiddenException.class,
                () -> guard.checkClientAccess(clientOfB, TestEntities.advisorPrincipal(1L)));
    }

    @Test
    void clientCanAccessOwnClient() {
        assertDoesNotThrow(() ->
                guard.checkClientAccess(clientOfA, TestEntities.clientPrincipal(10L)));
    }

    @Test
    void clientCannotAccessAnotherClient() {
        assertThrows(ForbiddenException.class,
                () -> guard.checkClientAccess(clientOfA, TestEntities.clientPrincipal(99L)));
    }

    // --- checkAccountAccess ---------------------------------------------------------------

    @Test
    void checkAccountAccessDelegatesToClientAccessAllowed() {
        Account account = TestEntities.account(100L, clientOfA, new BigDecimal("1000"));
        assertDoesNotThrow(() ->
                guard.checkAccountAccess(account, TestEntities.advisorPrincipal(1L)));
    }

    @Test
    void checkAccountAccessDelegatesToClientAccessDenied() {
        Account account = TestEntities.account(100L, clientOfA, new BigDecimal("1000"));
        assertThrows(ForbiddenException.class,
                () -> guard.checkAccountAccess(account, TestEntities.advisorPrincipal(2L)));
    }
}
