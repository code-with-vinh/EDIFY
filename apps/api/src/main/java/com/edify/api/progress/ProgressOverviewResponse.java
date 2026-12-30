package com.edify.api.progress;

public record ProgressOverviewResponse(
        long vocabularyTotal,
        long readingQuestionTotal,
        long listeningQuestionTotal,
        int weeklyTarget,
        int currentStreakDays,
        String activeLearningPath,
        String targetLevel) {
}
