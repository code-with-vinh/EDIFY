package com.edify.api.payment.presentation.dto;

import java.time.Instant;
import java.util.UUID;

import com.edify.api.subscription.domain.SubscriptionStatus;

public record AdminSubscriptionResponse(
        UUID userId,
        String email,
        String username,
        SubscriptionStatus status,
        boolean active,
        Instant currentPeriodStart,
        Instant currentPeriodEnd,
        Long sourcePaymentOrderId
) {
}
