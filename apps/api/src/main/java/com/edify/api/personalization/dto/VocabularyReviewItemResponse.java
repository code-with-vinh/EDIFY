package com.edify.api.personalization.dto;

import java.time.LocalDate;

import com.edify.api.personalization.ReviewResult;

public record VocabularyReviewItemResponse(
        Long id,
        Long vocabularyItemId,
        String word,
        String meaning,
        LocalDate dueDate,
        ReviewResult lastReviewResult,
        Integer nextReviewIntervalDays,
        int reviewCount
) {
}
