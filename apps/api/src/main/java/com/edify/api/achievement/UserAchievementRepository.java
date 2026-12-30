package com.edify.api.achievement;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

public interface UserAchievementRepository extends JpaRepository<UserAchievement, Long> {

    List<UserAchievement> findByUserId(UUID userId);

    boolean existsByUserIdAndAchievementCode(UUID userId, String achievementCode);
}
