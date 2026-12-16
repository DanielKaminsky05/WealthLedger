package com.wealthledger.portfolio.security;

import com.wealthledger.portfolio.domain.AppUser;
import com.wealthledger.portfolio.domain.Role;
import java.util.Collection;
import java.util.List;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

/**
 * Spring Security principal that also carries the advisor/client linkage used for access scoping.
 */
public class UserPrincipal implements UserDetails {

    private final String username;
    private final String password;
    private final Role role;
    private final Long advisorId;
    private final Long clientId;

    public UserPrincipal(AppUser user) {
        this.username = user.getUsername();
        this.password = user.getPassword();
        this.role = user.getRole();
        this.advisorId = user.getAdvisorId();
        this.clientId = user.getClientId();
    }

    public Role getRole() {
        return role;
    }

    public Long getAdvisorId() {
        return advisorId;
    }

    public Long getClientId() {
        return clientId;
    }

    public boolean isAdmin() {
        return role == Role.ADMIN;
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority("ROLE_" + role.name()));
    }

    @Override
    public String getPassword() {
        return password;
    }

    @Override
    public String getUsername() {
        return username;
    }

    @Override
    public boolean isAccountNonExpired() {
        return true;
    }

    @Override
    public boolean isAccountNonLocked() {
        return true;
    }

    @Override
    public boolean isCredentialsNonExpired() {
        return true;
    }

    @Override
    public boolean isEnabled() {
        return true;
    }
}
