package com.wealthledger.portfolio.auth;

import jakarta.validation.constraints.NotBlank;

public final class AuthDtos {

    private AuthDtos() {
    }

    public record LoginRequest(
            @NotBlank String username,
            @NotBlank String password) {
    }

    public record TokenResponse(
            String token,
            String tokenType,
            long expiresInSeconds,
            String role) {

        public static TokenResponse bearer(String token, long expiresInSeconds, String role) {
            return new TokenResponse(token, "Bearer", expiresInSeconds, role);
        }
    }
}
