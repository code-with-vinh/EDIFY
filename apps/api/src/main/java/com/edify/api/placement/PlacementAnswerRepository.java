package com.edify.api.placement;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

public interface PlacementAnswerRepository extends JpaRepository<PlacementAnswer, UUID> {
    boolean existsBySessionIdAndQuestionId(UUID sessionId, String questionId);
    List<PlacementAnswer> findBySessionIdOrderByCreatedAtAsc(UUID sessionId);
    List<PlacementAnswer> findBySessionIdAndQuestionSkillOrderByCreatedAtAsc(UUID sessionId, PlacementSkill skill);
}
