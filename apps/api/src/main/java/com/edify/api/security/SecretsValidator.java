package com.edify.api.security;

import java.nio.charset.StandardCharsets;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

/**
 * Production safety net. When the {@code prod} profile is active, refuse to
 * keep running with development defaults: weak/short JWT secret, default DB
 * credentials, default CORS, missing SePay secret. Failing fast at startup is
 * preferable to running with an insecure configuration in production.
 */
@Component
public class SecretsValidator {

    private static final Logger log = LoggerFactory.getLogger(SecretsValidator.class);
    private static final String DEFAULT_JWT_SECRET = "replace-with-at-least-32-byte-development-secret";
    private static final int MIN_JWT_SECRET_BYTES = 32;

    private final Environment environment;
    private final JwtProperties jwtProperties;
    private final String allowedOrigins;
    private final String dbUser;
    private final String dbPassword;
    private final String sepayWebhookSecret;
    private final boolean sepayWebhookAuthRequired;

    public SecretsValidator(
            Environment environment,
            JwtProperties jwtProperties,
            @Value("${app.cors.allowed-origins:}") String allowedOrigins,
            @Value("${spring.datasource.username:}") String dbUser,
            @Value("${spring.datasource.password:}") String dbPassword,
            @Value("${app.sepay.webhook-secret:}") String sepayWebhookSecret,
            @Value("${app.sepay.webhook-auth-required:true}") boolean sepayWebhookAuthRequired) {
        this.environment = environment;
        this.jwtProperties = jwtProperties;
        this.allowedOrigins = allowedOrigins;
        this.dbUser = dbUser;
        this.dbPassword = dbPassword;
        this.sepayWebhookSecret = sepayWebhookSecret;
        this.sepayWebhookAuthRequired = sepayWebhookAuthRequired;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void validate() {
        boolean prod = isProdProfile();
        if (!prod) {
            warnIfDevDefaults();
            return;
        }

        // Hard fail in prod — never run insecure.
        require(jwtProperties.getSecret() != null && !DEFAULT_JWT_SECRET.equals(jwtProperties.getSecret()),
                "APP_JWT_SECRET must be set explicitly in production (default value detected).");
        require(jwtSecretBytes() >= MIN_JWT_SECRET_BYTES,
                "APP_JWT_SECRET must be at least " + MIN_JWT_SECRET_BYTES + " bytes; got " + jwtSecretBytes() + ".");
        require(dbPassword != null && !dbPassword.isBlank(),
                "SPRING_DATASOURCE_PASSWORD must be set explicitly in production.");
        require(!"edify".equalsIgnoreCase(dbUser) || !"edify".equalsIgnoreCase(dbPassword),
                "Default Postgres credentials (edify/edify) detected in production. Provide SPRING_DATASOURCE_USERNAME/PASSWORD.");
        require(allowedOrigins != null && !allowedOrigins.isBlank() && !allowedOrigins.contains("localhost"),
                "APP_CORS_ALLOWED_ORIGINS must be set to your production origin(s); localhost is not allowed.");
        if (sepayWebhookAuthRequired) {
            require(sepayWebhookSecret != null && !sepayWebhookSecret.isBlank(),
                    "SEPAY_WEBHOOK_SECRET must be set when SEPAY_WEBHOOK_AUTH_REQUIRED=true.");
        }
        log.info("Production secrets validation passed.");
    }

    private void warnIfDevDefaults() {
        if (DEFAULT_JWT_SECRET.equals(jwtProperties.getSecret())) {
            log.warn("Using the default development JWT secret. This is INSECURE outside local development.");
        }
        if (jwtSecretBytes() < MIN_JWT_SECRET_BYTES) {
            log.warn("APP_JWT_SECRET is shorter than {} bytes. HMAC-SHA256 keys must be >=32 bytes.", MIN_JWT_SECRET_BYTES);
        }
    }

    private int jwtSecretBytes() {
        String secret = jwtProperties.getSecret();
        return secret == null ? 0 : secret.getBytes(StandardCharsets.UTF_8).length;
    }

    private boolean isProdProfile() {
        for (String profile : environment.getActiveProfiles()) {
            if ("prod".equalsIgnoreCase(profile) || "production".equalsIgnoreCase(profile)) {
                return true;
            }
        }
        return false;
    }

    private void require(boolean condition, String message) {
        if (!condition) {
            log.error("Production configuration check failed: {}", message);
            throw new IllegalStateException(message);
        }
    }
}
