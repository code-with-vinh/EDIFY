package com.edify.api.avatar;

import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.edify.api.avatar.dto.AvatarPurchaseResponse;
import com.edify.api.currency.CurrencyService;
import com.edify.api.exception.DuplicateResourceException;
import com.edify.api.user.User;
import com.edify.api.user.UserRepository;

@Service
public class AvatarPurchaseService {

    private final AvatarItemRepository itemRepository;
    private final UserAvatarItemRepository ownedRepository;
    private final CurrencyService currencyService;
    private final UserRepository userRepository;
    private final AvatarMapper mapper;

    public AvatarPurchaseService(
            AvatarItemRepository itemRepository,
            UserAvatarItemRepository ownedRepository,
            CurrencyService currencyService,
            UserRepository userRepository,
            AvatarMapper mapper) {
        this.itemRepository = itemRepository;
        this.ownedRepository = ownedRepository;
        this.currencyService = currencyService;
        this.userRepository = userRepository;
        this.mapper = mapper;
    }

    @Transactional
    public AvatarPurchaseResponse purchase(UUID userId, Long itemId) {
        AvatarItem item = itemRepository.findById(itemId)
                .filter(candidate -> candidate.getStatus() == AvatarItemStatus.ACTIVE)
                .orElseThrow(() -> new IllegalArgumentException("Active avatar item was not found"));
        if (ownedRepository.existsByUserIdAndItemId(userId, itemId)) {
            throw new DuplicateResourceException("Avatar item is already owned");
        }
        currencyService.spend(
                userId,
                item.getPrice(),
                "AVATAR_ITEM",
                item.getId(),
                "Purchased avatar item: " + item.getName(),
                "avatar-purchase:" + userId + ":" + item.getId());
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("Current user was not found"));
        ownedRepository.save(new UserAvatarItem(user, item, item.getPrice()));
        return new AvatarPurchaseResponse(mapper.toItemResponse(item, true, false), currencyService.wallet(userId));
    }
}
