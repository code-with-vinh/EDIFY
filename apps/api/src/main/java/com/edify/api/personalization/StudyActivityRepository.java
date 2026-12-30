package com.edify.api.personalization;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

public interface StudyActivityRepository extends JpaRepository<StudyActivity, Long> {

    List<StudyActivity> findByUserIdAndActivityDateGreaterThanEqual(UUID userId, LocalDate activityDate);

    List<StudyActivity> findTop20ByUserIdOrderByCreatedAtDesc(UUID userId);

    List<StudyActivity> findTop10ByUserIdOrderByCreatedAtDesc(UUID userId);

    long countByUserIdAndActivityDate(UUID userId, LocalDate activityDate);

    long countByUserIdAndActivityDateAndActivityTypeIn(
            UUID userId,
            LocalDate activityDate,
            Collection<LearningActivityType> activityTypes);
}
