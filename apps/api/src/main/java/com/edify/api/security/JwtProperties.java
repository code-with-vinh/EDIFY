package com.edify.api.security;

import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import jakarta.validation.constraints.NotBlank;

@Component
@ConfigurationProperties(prefix = "app.jwt")
public class JwtProperties {

    /**
     * HMAC-SHA256 signing secret. Must be at least 32 bytes when running in
     * the {@code prod} profile (validated by {@link SecretsValidator}).
     */
    @NotBlank
    private String secret = "replace-with-at-least-32-byte-development-secret";

    /**
     * Access-token lifetime. Keep short (<=2h); use refresh tokens for longer sessions.
     */
    private Duration expiration = Duration.ofMinutes(30);

    public String getSecret() {
        return secret;
    }

    public void setSecret(String secret) {
        this.secret = secret;
    }

    public Duration getExpiration() {
        return expiration;
    }

    public void setExpiration(Duration expiration) {
        this.expiration = expiration;
    }
}
