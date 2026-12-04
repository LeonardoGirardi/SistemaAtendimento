package com.girardi.helpdesk.security;

import com.girardi.helpdesk.config.HelpdeskProperties;
import com.girardi.helpdesk.domain.User;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.stereotype.Service;

/** Mints the access token returned by {@code POST /api/auth/login}. */
@Service
public class TokenService {

    private final JwtEncoder jwtEncoder;
    private final HelpdeskProperties properties;

    public TokenService(JwtEncoder jwtEncoder, HelpdeskProperties properties) {
        this.jwtEncoder = jwtEncoder;
        this.properties = properties;
    }

    public Token issue(User user) {
        Instant now = Instant.now();
        Instant expiresAt = now.plus(properties.jwt().expirationMinutes(), ChronoUnit.MINUTES);

        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(properties.jwt().issuer())
                .issuedAt(now)
                .expiresAt(expiresAt)
                .subject(user.getUsername())
                .claim("uid", user.getId().toString())
                // Read back by JwtGrantedAuthoritiesConverter with a ROLE_ prefix.
                .claim("roles", List.of(user.getAccountType().name()))
                .build();

        String value = jwtEncoder
                .encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims))
                .getTokenValue();

        return new Token(value, expiresAt);
    }

    public record Token(String value, Instant expiresAt) {}
}
