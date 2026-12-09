package com.rooster.security;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.List;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final JwtEncoder jwtEncoder;

    @Value("${app.security.allow-demo-login:false}")
    private boolean allowDemoLogin;

    @Value("${app.security.jwt-ttl-seconds:900}")
    private long jwtTtlSeconds;

    public AuthController(JwtEncoder jwtEncoder) {
        this.jwtEncoder = jwtEncoder;
    }

    public record TokenRequest(@Email @NotBlank String email, @NotBlank String role) {}
    public record TokenResponse(String accessToken, String tokenType, long expiresIn, String email, List<String> roles) {}

    @PostMapping("/token")
    public TokenResponse issueDemoToken(@Valid @RequestBody TokenRequest req) {
        if (!allowDemoLogin) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Demo token endpoint is disabled in production");
        }
        String normalizedRole = switch (req.role().toUpperCase()) {
            case "OPS_MANAGER", "ROLE_OPS_MANAGER" -> "OPS_MANAGER";
            case "POD_LEAD", "ROLE_POD_LEAD" -> "POD_LEAD";
            case "EMPLOYEE", "ROLE_EMPLOYEE" -> "EMPLOYEE";
            default -> throw new IllegalArgumentException("Unsupported role: " + req.role());
        };

        Instant now = Instant.now();
        List<String> roles = List.of(normalizedRole);
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer("rooster-calm-ledger")
                .issuedAt(now)
                .expiresAt(now.plusSeconds(jwtTtlSeconds))
                .subject(req.email().trim().toLowerCase())
                .claim("email", req.email().trim().toLowerCase())
                .claim("roles", roles)
                .build();

        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        String token = jwtEncoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
        return new TokenResponse(token, "Bearer", jwtTtlSeconds, req.email().trim().toLowerCase(), roles);
    }
}
