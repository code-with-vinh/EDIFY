package com.edify.api.placement;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.edify.api.personalization.LearnerLevel;

public interface PlacementQuestionRepository extends JpaRepository<PlacementQuestion, String> {
    List<PlacementQuestion> findBySkillAndCefrLevelAndStatusOrderByIdAsc(PlacementSkill skill, LearnerLevel level, PlacementContentStatus status);
    List<PlacementQuestion> findByStatusOrderBySkillAscCefrLevelAscIdAsc(PlacementContentStatus status);
}
