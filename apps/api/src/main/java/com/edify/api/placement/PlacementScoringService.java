package com.edify.api.placement;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;

import com.edify.api.personalization.LearnerLevel;

@Service
public class PlacementScoringService {
    public static final int MAX_QUESTIONS_PER_SKILL = 8;
    public static final int MIN_CONFIDENT_QUESTIONS_PER_SKILL = 7;

    private static final List<LearnerLevel> LEVELS = List.of(LearnerLevel.values());
    private static final Map<PlacementSkill, Double> WEIGHTS = Map.of(
            PlacementSkill.READING, 0.30,
            PlacementSkill.VOCABULARY, 0.25,
            PlacementSkill.GRAMMAR, 0.25,
            PlacementSkill.LISTENING, 0.20);

    public LevelUpdate updateLevel(
            LearnerLevel current,
            int correctStreak,
            int wrongStreak,
            boolean correct) {
        if (correct) {
            int nextCorrect = correctStreak + 1;
            if (nextCorrect >= 2) {
                return new LevelUpdate(increase(current), 0, 0);
            }
            return new LevelUpdate(current, nextCorrect, 0);
        }

        int nextWrong = wrongStreak + 1;
        if (nextWrong >= 2) {
            return new LevelUpdate(decrease(current), 0, 0);
        }
        return new LevelUpdate(current, 0, nextWrong);
    }

    public LearnerLevel initialLevel(PlacementSkill skill, LearnerLevel selfEstimate) {
        if (selfEstimate == LearnerLevel.A1) return LearnerLevel.A1;
        if (selfEstimate == LearnerLevel.B2 || selfEstimate == LearnerLevel.C1 || selfEstimate == LearnerLevel.C2) {
            return skill == PlacementSkill.READING ? LearnerLevel.B2 : LearnerLevel.B1;
        }
        return skill == PlacementSkill.READING ? LearnerLevel.B1 : LearnerLevel.A2;
    }

    public boolean shouldStop(int questionCount, int fastAnswerCount, Map<LearnerLevel, PlacementLevelScore> scores) {
        if (questionCount >= MAX_QUESTIONS_PER_SKILL) return true;
        return questionCount >= MIN_CONFIDENT_QUESTIONS_PER_SKILL && confidence(questionCount, fastAnswerCount, scores) >= 0.75;
    }

    public LearnerLevel skillLevel(Map<LearnerLevel, PlacementLevelScore> scores) {
        for (int index = LEVELS.size() - 1; index >= 0; index--) {
            LearnerLevel candidate = LEVELS.get(index);
            PlacementLevelScore score = scores.get(candidate);
            if (score != null && score.total() > 0 && score.accuracy() >= 0.65 && lowerLevelsStable(scores, index)) {
                return candidate;
            }
        }

        return scores.entrySet().stream()
                .filter(entry -> entry.getValue().total() > 0)
                .max(Comparator.comparingInt(entry -> LEVELS.indexOf(entry.getKey())))
                .map(Map.Entry::getKey)
                .orElse(LearnerLevel.A1);
    }

    public double confidence(int questionCount, int fastAnswerCount, Map<LearnerLevel, PlacementLevelScore> scores) {
        double answerCoverage = Math.min(1, questionCount / 7.0);
        long testedLevels = scores.values().stream().filter(score -> score.total() > 0).count();
        double boundaryEvidence = testedLevels >= 2 ? 0.20 : 0.05;
        double consistency = inconsistencyCount(scores) == 0 ? 0.20 : 0.05;
        double fastPenalty = fastAnswerCount >= 2 ? 0.15 : 0;
        return clamp(answerCoverage * 0.60 + boundaryEvidence + consistency - fastPenalty);
    }

    public LearnerLevel overallLevel(Map<PlacementSkill, LearnerLevel> skillLevels) {
        double weighted = WEIGHTS.entrySet().stream()
                .mapToDouble(entry -> score(skillLevels.getOrDefault(entry.getKey(), LearnerLevel.A1)) * entry.getValue())
                .sum();
        int provisional = Math.max(1, Math.min(6, (int) Math.floor(weighted + 0.5)));
        int minimum = skillLevels.values().stream().mapToInt(this::score).min().orElse(1);
        if (provisional - minimum >= 2) provisional--;
        return LEVELS.get(provisional - 1);
    }

    public List<PlacementSkill> weakSkills(Map<PlacementSkill, LearnerLevel> levels, LearnerLevel overall) {
        int overallScore = score(overall);
        List<PlacementSkill> weak = levels.entrySet().stream()
                .filter(entry -> score(entry.getValue()) < overallScore)
                .sorted(Comparator.comparingInt(entry -> score(entry.getValue())))
                .map(Map.Entry::getKey)
                .toList();
        if (!weak.isEmpty()) return weak;

        int minimum = levels.values().stream().mapToInt(this::score).min().orElse(overallScore);
        return levels.entrySet().stream()
                .filter(entry -> score(entry.getValue()) == minimum)
                .map(Map.Entry::getKey)
                .toList();
    }

    public String recommendedPath(LearnerLevel level, List<PlacementSkill> weakSkills) {
        String base = switch (level) {
            case A1 -> "A1_STARTER_PATH";
            case A2 -> "A2_FOUNDATION_PATH";
            case B1 -> "B1_EXPLORER_PATH";
            case B2 -> "B2_CHALLENGE_PATH";
            case C1 -> "C1_ADVANCED_PATH";
            case C2 -> "C2_MASTER_PATH";
        };
        return weakSkills.size() == 1 ? base + "_WITH_" + weakSkills.getFirst().name() + "_REPAIR" : base;
    }

    public String gameArea(LearnerLevel level) {
        return switch (level) {
            case A1 -> "Starter Village";
            case A2 -> "Daily Town";
            case B1 -> "Explorer City";
            case B2 -> "Challenge District";
            case C1 -> "Master Tower";
            case C2 -> "Legend Realm";
        };
    }

    private boolean lowerLevelsStable(Map<LearnerLevel, PlacementLevelScore> scores, int candidateIndex) {
        List<PlacementLevelScore> lower = new ArrayList<>();
        for (int index = 0; index < candidateIndex; index++) {
            PlacementLevelScore score = scores.get(LEVELS.get(index));
            if (score != null && score.total() > 0) lower.add(score);
        }
        if (lower.isEmpty()) return true;
        int correct = lower.stream().mapToInt(PlacementLevelScore::correct).sum();
        int total = lower.stream().mapToInt(PlacementLevelScore::total).sum();
        return total > 0 && (double) correct / total >= 0.60;
    }

    private int inconsistencyCount(Map<LearnerLevel, PlacementLevelScore> scores) {
        int inconsistent = 0;
        for (int low = 0; low < LEVELS.size(); low++) {
            PlacementLevelScore lowScore = scores.get(LEVELS.get(low));
            if (lowScore == null || lowScore.total() == 0 || lowScore.accuracy() >= 0.5) continue;
            for (int high = low + 1; high < LEVELS.size(); high++) {
                PlacementLevelScore highScore = scores.get(LEVELS.get(high));
                if (highScore != null && highScore.total() > 0 && highScore.accuracy() >= 0.65) inconsistent++;
            }
        }
        return inconsistent;
    }

    private LearnerLevel increase(LearnerLevel level) { return LEVELS.get(Math.min(LEVELS.size() - 1, LEVELS.indexOf(level) + 1)); }
    private LearnerLevel decrease(LearnerLevel level) { return LEVELS.get(Math.max(0, LEVELS.indexOf(level) - 1)); }
    private int score(LearnerLevel level) { return LEVELS.indexOf(level) + 1; }
    private double clamp(double value) { return Math.max(0, Math.min(1, value)); }

    public record LevelUpdate(LearnerLevel level, int correctStreak, int wrongStreak) {
    }
}
