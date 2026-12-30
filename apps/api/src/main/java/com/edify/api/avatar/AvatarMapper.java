package com.edify.api.avatar;

import java.util.Set;

import org.springframework.stereotype.Component;

import com.edify.api.avatar.dto.AvatarEquipmentResponse;
import com.edify.api.avatar.dto.AvatarItemResponse;
import com.edify.api.avatar.dto.OwnedAvatarItemResponse;

@Component
public class AvatarMapper {

    public AvatarItemResponse toItemResponse(AvatarItem item) {
        return toItemResponse(item, false, false);
    }

    public AvatarItemResponse toItemResponse(AvatarItem item, boolean owned, boolean equipped) {
        return new AvatarItemResponse(
                item.getId(),
                item.getName(),
                item.getCategory(),
                item.getRarity(),
                item.getCollection(),
                item.getPrice(),
                item.getAssetUrl(),
                item.getPreviewUrl(),
                item.getStatus(),
                owned,
                equipped,
                item.getCreatedAt(),
                item.getUpdatedAt());
    }

    public AvatarItemResponse toItemResponse(AvatarItem item, Set<Long> ownedIds, Set<Long> equippedIds) {
        return toItemResponse(item, ownedIds.contains(item.getId()), equippedIds.contains(item.getId()));
    }

    public OwnedAvatarItemResponse toOwnedResponse(UserAvatarItem owned, Set<Long> equippedIds) {
        return new OwnedAvatarItemResponse(
                owned.getId(),
                toItemResponse(owned.getItem(), true, equippedIds.contains(owned.getItem().getId())),
                owned.getPurchasePrice(),
                owned.getPurchasedAt());
    }

    public AvatarEquipmentResponse toEquipmentResponse(UserAvatarEquipment equipment) {
        return new AvatarEquipmentResponse(
                equipment.getCategory(),
                toItemResponse(equipment.getItem(), true, true),
                equipment.getEquippedAt());
    }
}
