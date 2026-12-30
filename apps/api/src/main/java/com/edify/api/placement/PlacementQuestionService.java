package com.edify.api.placement;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.springframework.stereotype.Service;

import com.edify.api.personalization.LearnerLevel;

@Service
public class PlacementQuestionService {
    private static final List<LearnerLevel> LEVELS = List.of(LearnerLevel.values());

    private final PlacementQuestionRepository questionRepository;
    private final PlacementAnswerRepository answerRepository;

    public PlacementQuestionService(PlacementQuestionRepository questionRepository, PlacementAnswerRepository answerRepository) {
        this.questionRepository = questionRepository;
        this.answerRepository = answerRepository;
    }

    public PlacementQuestion next(PlacementSession session, PlacementSkillState state) {
        Set<String> asked = new HashSet<>(answerRepository
                .findBySessionIdAndQuestionSkillOrderByCreatedAtAsc(session.getId(), state.getSkill())
                .stream().map(answer -> answer.getQuestion().getId()).toList());

        int currentIndex = LEVELS.indexOf(state.getCurrentLevel());
        for (int distance = 0; distance < LEVELS.size(); distance++) {
            int[] indexes = distance == 0
                    ? new int[] {currentIndex}
                    : new int[] {currentIndex - distance, currentIndex + distance};
            for (int index : indexes) {
                if (index < 0 || index >= LEVELS.size()) continue;
                PlacementQuestion candidate = questionRepository
                        .findBySkillAndCefrLevelAndStatusOrderByIdAsc(
                                state.getSkill(), LEVELS.get(index), PlacementContentStatus.ACTIVE)
                        .stream()
                        .filter(question -> !asked.contains(question.getId()))
                        .findFirst()
                        .orElse(null);
                if (candidate != null) return candidate;
            }
        }
        throw new IllegalStateException("No unused active placement question is available for " + state.getSkill());
    }
}
