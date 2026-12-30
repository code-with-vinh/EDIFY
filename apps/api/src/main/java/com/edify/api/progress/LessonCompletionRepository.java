package com.edify.api.progress;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import com.edify.api.common.ModuleType;

public interface LessonCompletionRepository extends JpaRepository<LessonCompletion, Long> {

    boolean existsByUserIdAndModuleTypeAndLessonId(UUID userId, ModuleType moduleType, Long lessonId);

    Optional<LessonCompletion> findByUserIdAndModuleTypeAndLessonId(UUID userId, ModuleType moduleType, Long lessonId);

    List<LessonCompletion> findByUserIdAndModuleType(UUID userId, ModuleType moduleType);

    long countByUserIdAndModuleType(UUID userId, ModuleType moduleType);

    @Query("select max(c.completedAt) from LessonCompletion c where c.user.id = :userId")
    Instant findLatestCompletedAt(UUID userId);
}
