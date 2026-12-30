package com.edify.api.exception;

import java.time.Instant;
import java.util.Map;

import org.slf4j.MDC;

import com.edify.api.common.RequestIdFilter;

public record ApiErrorResponse(
        Instant timestamp,
        int status,
        String code,
        String message,
        String requestId,
        Map<String, Object> details
) {
    public static ApiErrorResponse of(int status, String code, String message) {
        return new ApiErrorResponse(Instant.now(), status, code, message, currentRequestId(), Map.of());
    }

    public static ApiErrorResponse of(int status, String code, String message, Map<String, Object> details) {
        return new ApiErrorResponse(
                Instant.now(),
                status,
                code,
                message,
                currentRequestId(),
                details == null ? Map.of() : details);
    }

    private static String currentRequestId() {
        String value = MDC.get(RequestIdFilter.MDC_KEY);
        return value == null ? "" : value;
    }
}
