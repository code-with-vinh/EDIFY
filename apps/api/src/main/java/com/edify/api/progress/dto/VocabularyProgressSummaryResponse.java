package com.edify.api.progress.dto;

import java.math.BigDecimal;

public record VocabularyProgressSummaryResponse(
        int studiedWords,
        int learnedWords,
        int masteredWords,
        int needsReviewWords,
        int hardWords,
        int bookmarkedWords,
        int reviewQueueCount,
        int knownWords,
        int unknownWords,
        int easyWords,
        BigDecimal masteryPercentage
) {
}
