package com.edify.api.vocabulary.dto;

import java.util.List;

public record VocabularyQuizResultResponse(
        VocabularyQuizSessionResponse session,
        List<VocabularyQuizReviewItemResponse> reviewItems,
        List<VocabularyQuizWrongWordResponse> wrongWords,
        int xpEarned,
        int nonLaEarned
) {
}
