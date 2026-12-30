package com.edify.api.payment.presentation.dto;

import java.math.BigDecimal;
import java.time.Instant;

import com.edify.api.payment.domain.PaymentOrderStatus;
import com.edify.api.subscription.presentation.dto.SubscriptionPlanResponse;

public record PaymentOrderResponse(
        Long id,
        String orderCode,
        SubscriptionPlanResponse plan,
        BigDecimal amount,
        String currency,
        PaymentOrderStatus status,
        String providerReference,
        String verificationSummary,
        Instant createdAt,
        Instant updatedAt
) {
}
