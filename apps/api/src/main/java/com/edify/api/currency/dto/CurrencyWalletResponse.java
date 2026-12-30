package com.edify.api.currency.dto;

import java.util.UUID;

public record CurrencyWalletResponse(
        Long id,
        UUID userId,
        int balance,
        int totalEarned,
        int totalSpent
) {
}
