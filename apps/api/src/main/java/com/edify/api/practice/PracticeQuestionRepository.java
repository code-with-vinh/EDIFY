package com.edify.api.practice;

import java.util.List;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PracticeQuestionRepository extends JpaRepository<PracticeQuestion, Long> {
    @EntityGraph(attributePaths = "options")
    List<PracticeQuestion> findBySkillOrderByIdAsc(PracticeSkill skill);

    long countBySkill(PracticeSkill skill);
}
