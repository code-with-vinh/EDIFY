package com.edify.api.subscription.presentation.dto;

import java.math.BigDecimal;
import java.util.List;

public record SubscriptionPlanResponse(
        Long id,
        String code,
        String name,
        int durationDays,
        BigDecimal priceAmount,
        String currency,
        List<String> benefits
) {
}
