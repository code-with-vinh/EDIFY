package com.edify.api.progress.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import com.edify.api.common.ModuleType;
import com.edify.api.personalization.LearningModule;
import com.edify.api.personalization.dto.LearningActivityResponse;

public record ProgressResponse(
        int learnedVocabularyCount,
        Map<ModuleType, Integer> completedLessonsByModule,
        List<AttemptSummaryResponse> recentScores,
        Instant lastActivityAt,
        Map<ModuleType, BigDecimal> moduleCompletion,
        VocabularyProgressSummaryResponse vocabulary,
        List<ModuleProgressResponse> modules,
        List<RecentScoreResponse> recentScoreDetails,
        List<RecentScoreResponse> recentVocabularyQuizAttempts,
        List<LearningActivityResponse> lastActivities,
        Map<LearningModule, LearningActivityResponse> lastActivityByModule,
        Instant generatedAt
) {
    public ProgressResponse(
            int learnedVocabularyCount,
            Map<ModuleType, Integer> completedLessonsByModule,
            List<AttemptSummaryResponse> recentScores,
            Instant lastActivityAt,
            Map<ModuleType, BigDecimal> moduleCompletion) {
        this(
                learnedVocabularyCount,
                completedLessonsByModule,
                recentScores,
                lastActivityAt,
                moduleCompletion,
                new VocabularyProgressSummaryResponse(0, learnedVocabularyCount, 0, 0, 0, 0, 0, 0, 0, 0, BigDecimal.ZERO),
                List.of(),
                List.of(),
                List.of(),
                List.of(),
                new EnumMap<>(LearningModule.class),
                Instant.now());
    }
}
