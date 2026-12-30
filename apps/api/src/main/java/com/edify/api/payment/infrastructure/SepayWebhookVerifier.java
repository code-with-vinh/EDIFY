package com.edify.api.payment.infrastructure;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.security.MessageDigest;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class SepayWebhookVerifier {

    private static final long ALLOWED_CLOCK_SKEW_SECONDS = 300;

    private final String webhookSecret;
    private final boolean authRequired;

    @Autowired
    public SepayWebhookVerifier(
            @Value("${app.sepay.webhook-secret:}") String webhookSecret,
            @Value("${app.sepay.webhook-auth-required:true}") boolean authRequired) {
        this.webhookSecret = webhookSecret;
        this.authRequired = authRequired;
    }

    public SepayWebhookVerifier(String webhookSecret) {
        this(webhookSecret, true);
    }

    public boolean verify(String rawBody, String signature, String timestampHeader) {
        if (webhookSecret == null || webhookSecret.isBlank()) {
            return !authRequired;
        }
        if (rawBody == null || signature == null || signature.isBlank() || timestampHeader == null || timestampHeader.isBlank()) {
            return false;
        }
        long timestamp = parseTimestamp(timestampHeader);
        if (timestamp <= 0 || Math.abs(Instant.now().getEpochSecond() - timestamp) > ALLOWED_CLOCK_SKEW_SECONDS) {
            return false;
        }
        String expected = "sha256=" + hmacSha256(timestamp + "." + rawBody);
        return MessageDigest.isEqual(
                expected.getBytes(StandardCharsets.UTF_8),
                signature.getBytes(StandardCharsets.UTF_8));
    }

    private long parseTimestamp(String value) {
        try {
            return Long.parseLong(value.trim());
        } catch (NumberFormatException exception) {
            return -1;
        }
    }

    private String hmacSha256(String data) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(webhookSecret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            byte[] digest = mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
            StringBuilder builder = new StringBuilder();
            for (byte value : digest) {
                builder.append(String.format("%02x", value));
            }
            return builder.toString();
        } catch (Exception exception) {
            throw new IllegalStateException("Unable to verify SePay webhook signature", exception);
        }
    }
}
