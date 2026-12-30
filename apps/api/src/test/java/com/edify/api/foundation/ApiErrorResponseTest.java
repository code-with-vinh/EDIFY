package com.edify.api.foundation;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;

import org.junit.jupiter.api.Test;

import com.edify.api.exception.ApiErrorResponse;

class ApiErrorResponseTest {

    @Test
    void createsStructuredErrorWithoutSensitiveDetails() {
        ApiErrorResponse response = ApiErrorResponse.of(
                400,
                "VALIDATION_ERROR",
                "Request validation failed",
                Map.of("fields", Map.of("email", "must be valid")));

        assertThat(response.status()).isEqualTo(400);
        assertThat(response.code()).isEqualTo("VALIDATION_ERROR");
        assertThat(response.details()).containsKey("fields");
        assertThat(response.timestamp()).isNotNull();
    }
}
