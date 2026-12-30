package com.edify.api.ranking;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

public interface LearningPointEventRepository extends JpaRepository<LearningPointEvent, Long> {

    Optional<LearningPointEvent> findByDeduplicationKey(String deduplicationKey);

    List<LearningPointEvent> findByEventDate(LocalDate eventDate);

    List<LearningPointEvent> findByEventWeek(LocalDate eventWeek);

    List<LearningPointEvent> findByUserIdOrderByOccurredAtDesc(UUID userId);

    List<LearningPointEvent> findTop10ByUserIdOrderByOccurredAtDesc(UUID userId);

    List<LearningPointEvent> findByEventDateAndUserIdIn(LocalDate eventDate, Collection<UUID> userIds);

    List<LearningPointEvent> findByEventWeekAndUserIdIn(LocalDate eventWeek, Collection<UUID> userIds);
}
