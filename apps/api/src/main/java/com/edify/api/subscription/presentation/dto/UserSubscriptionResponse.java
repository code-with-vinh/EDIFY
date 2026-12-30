package com.edify.api.subscription.presentation.dto;

import java.time.Instant;

import com.edify.api.subscription.domain.SubscriptionStatus;

public record UserSubscriptionResponse(
        SubscriptionStatus status,
        boolean active,
        Instant currentPeriodStart,
        Instant currentPeriodEnd,
        Long sourcePaymentOrderId
) {
}
