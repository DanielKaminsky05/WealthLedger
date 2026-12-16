package com.wealthledger.portfolio.security;

import java.util.Optional;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

/**
 * Convenience accessor for the authenticated {@link UserPrincipal}.
 */
@Component
public class CurrentUser {

    public Optional<UserPrincipal> principal() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof UserPrincipal up) {
            return Optional.of(up);
        }
        return Optional.empty();
    }

    public UserPrincipal require() {
        return principal().orElseThrow(() -> new IllegalStateException("No authenticated user in context"));
    }

    public String username() {
        return principal().map(UserPrincipal::getUsername).orElse("system");
    }
}
