package com.edify.api.progress;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.edify.api.common.ModuleType;

public interface UserProgressRepository extends JpaRepository<UserProgress, Long> {

    List<UserProgress> findByUserId(UUID userId);

    Optional<UserProgress> findByUserIdAndModuleType(UUID userId, ModuleType moduleType);
}
