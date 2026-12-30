package com.edify.api.quiz;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import com.edify.api.common.ActivityType;

public interface QuizAttemptRepository extends JpaRepository<QuizAttempt, Long> {

    List<QuizAttempt> findTop5ByUserIdOrderBySubmittedAtDesc(UUID userId);

    long countByUserIdAndActivityType(UUID userId, ActivityType activityType);

    @Query("select count(distinct a.activityId) from QuizAttempt a where a.user.id = :userId and a.activityType = :activityType")
    long countDistinctActivityIdByUserIdAndActivityType(UUID userId, ActivityType activityType);

    @Query("select distinct a.activityId from QuizAttempt a where a.user.id = :userId and a.activityType = :activityType")
    List<Long> findDistinctActivityIdsByUserIdAndActivityType(UUID userId, ActivityType activityType);

    @Query("select max(a.submittedAt) from QuizAttempt a where a.user.id = :userId")
    Instant findLatestSubmittedAt(UUID userId);
}
