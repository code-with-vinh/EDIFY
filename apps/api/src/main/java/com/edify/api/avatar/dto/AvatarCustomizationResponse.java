package com.edify.api.avatar.dto;

import java.util.List;

import com.edify.api.currency.dto.CurrencyWalletResponse;

public record AvatarCustomizationResponse(
        CurrencyWalletResponse wallet,
        List<OwnedAvatarItemResponse> ownedItems,
        List<AvatarEquipmentResponse> equipment
) {
}
