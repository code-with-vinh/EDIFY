package com.edify.api.avatar;

import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.edify.api.avatar.dto.AvatarCustomizationResponse;
import com.edify.api.avatar.dto.AvatarEquipmentResponse;
import com.edify.api.avatar.dto.OwnedAvatarItemResponse;
import com.edify.api.currency.CurrencyService;
import com.edify.api.user.User;
import com.edify.api.user.UserRepository;

@Service
public class AvatarEquipmentService {

    private static final Set<AvatarCategory> SET_COMPONENT_CATEGORIES = Set.of(
            AvatarCategory.SHIRT,
            AvatarCategory.PANTS,
            AvatarCategory.HAT);

    private final UserAvatarItemRepository ownedRepository;
    private final UserAvatarEquipmentRepository equipmentRepository;
    private final UserRepository userRepository;
    private final CurrencyService currencyService;
    private final AvatarMapper mapper;

    public AvatarEquipmentService(
            UserAvatarItemRepository ownedRepository,
            UserAvatarEquipmentRepository equipmentRepository,
            UserRepository userRepository,
            CurrencyService currencyService,
            AvatarMapper mapper) {
        this.ownedRepository = ownedRepository;
        this.equipmentRepository = equipmentRepository;
        this.userRepository = userRepository;
        this.currencyService = currencyService;
        this.mapper = mapper;
    }

    @Transactional(readOnly = true)
    public AvatarCustomizationResponse avatar(UUID userId) {
        List<UserAvatarEquipment> equipment = equipmentRepository.findByUserId(userId);
        Set<Long> equippedIds = equipment.stream()
                .map(entry -> entry.getItem().getId())
                .collect(Collectors.toSet());
        List<OwnedAvatarItemResponse> owned = ownedRepository.findByUserIdOrderByPurchasedAtDesc(userId).stream()
                .map(item -> mapper.toOwnedResponse(item, equippedIds))
                .toList();
        List<AvatarEquipmentResponse> equipped = equipment.stream()
                .map(mapper::toEquipmentResponse)
                .toList();
        return new AvatarCustomizationResponse(currencyService.wallet(userId), owned, equipped);
    }

    @Transactional
    public AvatarCustomizationResponse equip(UUID userId, Long itemId) {
        UserAvatarItem owned = ownedRepository.findByUserIdAndItemId(userId, itemId)
                .orElseThrow(() -> new IllegalArgumentException("Avatar item is not owned"));
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("Current user was not found"));
        AvatarItem item = owned.getItem();
        clearConflictingEquipment(userId, item.getCategory());
        UserAvatarEquipment equipment = equipmentRepository.findByUserIdAndCategory(userId, item.getCategory())
                .orElseGet(() -> new UserAvatarEquipment(user, item.getCategory(), item));
        equipment.replaceWith(item);
        equipmentRepository.save(equipment);
        return avatar(userId);
    }

    private void clearConflictingEquipment(UUID userId, AvatarCategory category) {
        if (category == AvatarCategory.SET) {
            equipmentRepository.deleteByUserIdAndCategoryIn(userId, SET_COMPONENT_CATEGORIES);
        } else if (SET_COMPONENT_CATEGORIES.contains(category)) {
            equipmentRepository.deleteByUserIdAndCategory(userId, AvatarCategory.SET);
        }
    }

    @Transactional
    public AvatarCustomizationResponse unequip(UUID userId, AvatarCategory category) {
        equipmentRepository.deleteByUserIdAndCategory(userId, category);
        return avatar(userId);
    }
}
