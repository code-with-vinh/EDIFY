package com.edify.api.security;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Collection;
import java.util.Date;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import javax.crypto.SecretKey;

import org.springframework.stereotype.Component;

import com.edify.api.common.RoleCode;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;

@Component
public class JwtTokenProvider {

    private final JwtProperties properties;

    public JwtTokenProvider(JwtProperties properties) {
        this.properties = properties;
    }

    public String createToken(UUID userId, String email, Collection<RoleCode> roles) {
        Instant now = Instant.now();
        List<String> roleValues = roles.stream().map(RoleCode::name).toList();

        return Jwts.builder()
                .subject(userId.toString())
                .claim("email", email)
                .claim("roles", roleValues)
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plus(properties.getExpiration())))
                .signWith(signingKey())
                .compact();
    }

    public CurrentUser parse(String token) {
        Claims claims = Jwts.parser()
                .verifyWith(signingKey())
                .build()
                .parseSignedClaims(token)
                .getPayload();

        UUID userId = UUID.fromString(claims.getSubject());
        String email = claims.get("email", String.class);
        Object rolesClaim = claims.get("roles");
        Set<RoleCode> roles = ((List<?>) rolesClaim).stream()
                .map(String.class::cast)
                .map(RoleCode::valueOf)
                .collect(Collectors.toUnmodifiableSet());

        return new CurrentUser(userId, email, roles);
    }

    private SecretKey signingKey() {
        byte[] bytes = properties.getSecret().getBytes(StandardCharsets.UTF_8);

        if (bytes.length >= 32) {
            return Keys.hmacShaKeyFor(bytes);
        }

        // Test/dev convenience: pad short secrets to satisfy HS256 length.
        // Production startup is blocked earlier by SecretsValidator so we
        // never reach here with a short key in prod.
        byte[] padded = new byte[32];
        System.arraycopy(bytes, 0, padded, 0, bytes.length);
        return Keys.hmacShaKeyFor(padded);
    }
}
