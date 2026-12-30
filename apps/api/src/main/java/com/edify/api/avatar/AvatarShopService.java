package com.edify.api.avatar;

import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.edify.api.avatar.dto.AvatarItemResponse;

@Service
public class AvatarShopService {

    private final AvatarItemRepository itemRepository;
    private final UserAvatarItemRepository ownedRepository;
    private final UserAvatarEquipmentRepository equipmentRepository;
    private final AvatarMapper mapper;

    public AvatarShopService(
            AvatarItemRepository itemRepository,
            UserAvatarItemRepository ownedRepository,
            UserAvatarEquipmentRepository equipmentRepository,
            AvatarMapper mapper) {
        this.itemRepository = itemRepository;
        this.ownedRepository = ownedRepository;
        this.equipmentRepository = equipmentRepository;
        this.mapper = mapper;
    }

    @Transactional(readOnly = true)
    public List<AvatarItemResponse> activeItems(UUID userId, AvatarCategory category, AvatarCollection collection) {
        Set<Long> ownedIds = ownedRepository.findByUserIdOrderByPurchasedAtDesc(userId).stream()
                .map(owned -> owned.getItem().getId())
                .collect(Collectors.toSet());
        Set<Long> equippedIds = equipmentRepository.findByUserId(userId).stream()
                .map(equipment -> equipment.getItem().getId())
                .collect(Collectors.toSet());
        List<AvatarItem> items = resolveItems(category, collection);
        return items.stream()
                .map(item -> mapper.toItemResponse(item, ownedIds, equippedIds))
                .toList();
    }

    private List<AvatarItem> resolveItems(AvatarCategory category, AvatarCollection collection) {
        if (collection != null) {
            return itemRepository.findByStatusAndCollectionOrderByIdAsc(AvatarItemStatus.ACTIVE, collection);
        }
        if (category != null) {
            return itemRepository.findByStatusAndCategoryOrderByIdAsc(AvatarItemStatus.ACTIVE, category);
        }
        return itemRepository.findByStatusOrderByIdAsc(AvatarItemStatus.ACTIVE);
    }
}
