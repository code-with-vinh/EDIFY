package com.edify.api.avatar;

import java.util.List;
import java.util.Optional;
import java.util.Collection;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

public interface UserAvatarEquipmentRepository extends JpaRepository<UserAvatarEquipment, Long> {
    List<UserAvatarEquipment> findByUserId(UUID userId);
    List<UserAvatarEquipment> findByUserIdIn(Collection<UUID> userIds);
    Optional<UserAvatarEquipment> findByUserIdAndCategory(UUID userId, AvatarCategory category);
    void deleteByUserIdAndCategory(UUID userId, AvatarCategory category);
    void deleteByUserIdAndCategoryIn(UUID userId, Collection<AvatarCategory> categories);
}
