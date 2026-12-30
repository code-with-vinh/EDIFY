package com.edify.api.placement;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

public interface PlacementSkillStateRepository extends JpaRepository<PlacementSkillState, Long> {
    Optional<PlacementSkillState> findBySessionIdAndSkill(UUID sessionId, PlacementSkill skill);
    List<PlacementSkillState> findBySessionIdOrderByIdAsc(UUID sessionId);
}
