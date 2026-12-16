package com.wealthledger.portfolio.security;

import com.wealthledger.portfolio.domain.Account;
import com.wealthledger.portfolio.domain.Client;
import com.wealthledger.portfolio.error.ForbiddenException;
import java.util.Objects;
import org.springframework.stereotype.Component;

/**
 * Centralizes service-layer access scoping:
 * <ul>
 *   <li>ADMIN sees everything.</li>
 *   <li>ADVISOR sees only their own clients (and those clients' accounts).</li>
 *   <li>CLIENT sees only their own accounts.</li>
 * </ul>
 * These checks run in the service layer (not just URL rules) so they are unit-testable.
 */
@Component
public class AccessGuard {

    /**
     * The advisor id a listing should be restricted to, or {@code null} for no restriction (ADMIN).
     * A CLIENT is not permitted to browse the client roster.
     */
    public Long advisorScope(UserPrincipal principal) {
        return switch (principal.getRole()) {
            case ADMIN -> null;
            case ADVISOR -> principal.getAdvisorId();
            case CLIENT -> throw new ForbiddenException("Clients may not list clients");
        };
    }

    public void checkClientAccess(Client client, UserPrincipal principal) {
        switch (principal.getRole()) {
            case ADMIN -> { /* full access */ }
            case ADVISOR -> {
                if (!Objects.equals(client.getAdvisor().getId(), principal.getAdvisorId())) {
                    throw new ForbiddenException("Client " + client.getId() + " belongs to another advisor");
                }
            }
            case CLIENT -> {
                if (!Objects.equals(client.getId(), principal.getClientId())) {
                    throw new ForbiddenException("Client " + client.getId() + " is not accessible");
                }
            }
        }
    }

    public void checkAccountAccess(Account account, UserPrincipal principal) {
        checkClientAccess(account.getClient(), principal);
    }
}
