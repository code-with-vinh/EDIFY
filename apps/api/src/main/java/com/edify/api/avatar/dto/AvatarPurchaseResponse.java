package com.edify.api.avatar.dto;

import com.edify.api.currency.dto.CurrencyWalletResponse;

public record AvatarPurchaseResponse(
        AvatarItemResponse item,
        CurrencyWalletResponse wallet
) {
}
