package com.edify.api.currency.dto;

import java.time.Instant;

import com.edify.api.currency.CurrencyTransactionType;

public record CurrencyTransactionResponse(
        Long id,
        CurrencyTransactionType type,
        int amount,
        String sourceType,
        Long sourceId,
        String description,
        int balanceAfter,
        String deduplicationKey,
        Instant createdAt
) {
}
