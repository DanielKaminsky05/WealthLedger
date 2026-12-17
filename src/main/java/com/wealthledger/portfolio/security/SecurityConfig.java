package com.wealthledger.portfolio.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    private static final String[] PUBLIC_PATHS = {
            "/swagger-ui.html",
            "/swagger-ui/**",
            "/v3/api-docs/**",
            "/actuator/health",
            "/actuator/info"
    };

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
                .csrf(csrf -> csrf.disable())
                .sessionManagement(sm -> sm.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(PUBLIC_PATHS).permitAll()
                        // Advisor administration is ADMIN-only.
                        .requestMatchers("/advisors/**").hasRole("ADMIN")
                        // Reference data writes are restricted to staff.
                        .requestMatchers(HttpMethod.POST, "/securities/**").hasAnyRole("ADMIN", "ADVISOR")
                        .requestMatchers(HttpMethod.PUT, "/securities/**").hasAnyRole("ADMIN", "ADVISOR")
                        .requestMatchers(HttpMethod.DELETE, "/securities/**").hasAnyRole("ADMIN", "ADVISOR")
                        // Client & account mutations are staff-only; reads are scoped in the service layer.
                        .requestMatchers(HttpMethod.POST, "/clients/**", "/accounts/**").hasAnyRole("ADMIN", "ADVISOR")
                        .requestMatchers(HttpMethod.PUT, "/clients/**", "/accounts/**").hasAnyRole("ADMIN", "ADVISOR")
                        .requestMatchers(HttpMethod.DELETE, "/clients/**", "/accounts/**").hasAnyRole("ADMIN", "ADVISOR")
                        .requestMatchers("/trades/**").hasAnyRole("ADMIN", "ADVISOR")
                        // Everything else just needs an authenticated user.
                        .anyRequest().authenticated())
                .httpBasic(Customizer.withDefaults());
        return http.build();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
