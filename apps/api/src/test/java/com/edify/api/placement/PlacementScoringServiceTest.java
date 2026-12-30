package com.edify.api.placement;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.EnumMap;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.edify.api.personalization.LearnerLevel;

class PlacementScoringServiceTest {

    private final PlacementScoringService service = new PlacementScoringService();

    @Test
    void movesUpAfterTwoCorrectAnswersAndStaysBoundedAtC2() {
        var first = service.updateLevel(LearnerLevel.A2, 0, 0, true);
        assertThat(first.level()).isEqualTo(LearnerLevel.A2);
        assertThat(first.correctStreak()).isEqualTo(1);

        var second = service.updateLevel(first.level(), first.correctStreak(), first.wrongStreak(), true);
        assertThat(second.level()).isEqualTo(LearnerLevel.B1);
        assertThat(second.correctStreak()).isZero();

        var c2 = service.updateLevel(LearnerLevel.C2, 1, 0, true);
        assertThat(c2.level()).isEqualTo(LearnerLevel.C2);
    }

    @Test
    void movesDownAfterTwoWrongAnswersAndStaysBoundedAtA1() {
        var first = service.updateLevel(LearnerLevel.B1, 0, 0, false);
        var second = service.updateLevel(first.level(), first.correctStreak(), first.wrongStreak(), false);
        assertThat(second.level()).isEqualTo(LearnerLevel.A2);

        var a1 = service.updateLevel(LearnerLevel.A1, 0, 1, false);
        assertThat(a1.level()).isEqualTo(LearnerLevel.A1);
    }

    @Test
    void selectsHighestStableSkillLevel() {
        Map<LearnerLevel, PlacementLevelScore> scores = new EnumMap<>(LearnerLevel.class);
        scores.put(LearnerLevel.A2, new PlacementLevelScore(2, 2));
        scores.put(LearnerLevel.B1, new PlacementLevelScore(2, 3));
        scores.put(LearnerLevel.B2, new PlacementLevelScore(0, 2));

        assertThat(service.skillLevel(scores)).isEqualTo(LearnerLevel.B1);
    }

    @Test
    void stopsAtEightOrAtSevenWithStableConfidence() {
        Map<LearnerLevel, PlacementLevelScore> stable = new EnumMap<>(LearnerLevel.class);
        stable.put(LearnerLevel.A2, new PlacementLevelScore(2, 2));
        stable.put(LearnerLevel.B1, new PlacementLevelScore(2, 2));
        stable.put(LearnerLevel.B2, new PlacementLevelScore(2, 2));

        assertThat(service.shouldStop(6, 0, stable)).isFalse();
        assertThat(service.shouldStop(7, 0, stable)).isTrue();
        assertThat(service.shouldStop(8, 6, Map.of())).isTrue();
    }

    @Test
    void fastAnswersReduceConfidence() {
        Map<LearnerLevel, PlacementLevelScore> scores = Map.of(
                LearnerLevel.A2, new PlacementLevelScore(2, 2),
                LearnerLevel.B1, new PlacementLevelScore(2, 3));

        assertThat(service.confidence(5, 3, scores)).isLessThan(service.confidence(5, 0, scores));
    }

    @Test
    void strongA2StarterReachesC1CheckpointBeforeStopping() {
        Map<LearnerLevel, PlacementLevelScore> scores = new EnumMap<>(LearnerLevel.class);
        scores.put(LearnerLevel.A2, new PlacementLevelScore(2, 2));
        scores.put(LearnerLevel.B1, new PlacementLevelScore(2, 2));
        scores.put(LearnerLevel.B2, new PlacementLevelScore(2, 2));

        assertThat(service.shouldStop(6, 0, scores)).isFalse();

        scores.put(LearnerLevel.C1, new PlacementLevelScore(1, 1));
        assertThat(service.shouldStop(7, 0, scores)).isTrue();
        assertThat(service.skillLevel(scores)).isEqualTo(LearnerLevel.C1);
    }

    @Test
    void calculatesWeightedOverallAndProtectsAgainstSevereWeakness() {
        Map<PlacementSkill, LearnerLevel> levels = new EnumMap<>(PlacementSkill.class);
        levels.put(PlacementSkill.READING, LearnerLevel.C1);
        levels.put(PlacementSkill.VOCABULARY, LearnerLevel.C1);
        levels.put(PlacementSkill.GRAMMAR, LearnerLevel.C1);
        levels.put(PlacementSkill.LISTENING, LearnerLevel.A1);

        assertThat(service.overallLevel(levels)).isEqualTo(LearnerLevel.B1);
        assertThat(service.weakSkills(levels, LearnerLevel.B1)).containsExactly(PlacementSkill.LISTENING);
    }
}
