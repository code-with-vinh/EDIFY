package com.edify.api.avatar;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

public interface UserAvatarItemRepository extends JpaRepository<UserAvatarItem, Long> {
    boolean existsByUserIdAndItemId(UUID userId, Long itemId);
    Optional<UserAvatarItem> findByUserIdAndItemId(UUID userId, Long itemId);
    List<UserAvatarItem> findByUserIdOrderByPurchasedAtDesc(UUID userId);
}
