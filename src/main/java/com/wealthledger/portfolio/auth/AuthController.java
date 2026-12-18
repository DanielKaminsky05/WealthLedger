package com.wealthledger.portfolio.auth;

import com.wealthledger.portfolio.auth.AuthDtos.LoginRequest;
import com.wealthledger.portfolio.auth.AuthDtos.TokenResponse;
import com.wealthledger.portfolio.security.UserPrincipal;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Issues JWTs in exchange for valid credentials. The token can then be sent as
 * {@code Authorization: Bearer <token>} instead of HTTP Basic.
 */
@RestController
@RequestMapping("/auth")
@Tag(name = "Auth", description = "Obtain a JWT for subsequent requests")
@SecurityRequirements // login itself needs no auth
public class AuthController {

    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;

    public AuthController(AuthenticationManager authenticationManager, JwtService jwtService) {
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
    }

    @PostMapping("/login")
    @Operation(summary = "Exchange username/password for a JWT")
    public TokenResponse login(@Valid @RequestBody LoginRequest request) {
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.username(), request.password()));
        UserPrincipal principal = (UserPrincipal) authentication.getPrincipal();
        String role = principal.getRole().name();
        String token = jwtService.generateToken(principal.getUsername(), role);
        return TokenResponse.bearer(token, jwtService.getExpirationSeconds(), role);
    }
}
