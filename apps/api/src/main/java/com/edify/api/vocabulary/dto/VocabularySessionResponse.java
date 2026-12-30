package com.edify.api.vocabulary.dto;

import java.time.Instant;
import java.util.List;

import com.edify.api.vocabulary.FlashcardResponse;
import com.edify.api.vocabulary.VocabularyLearningSessionStatus;

public record VocabularySessionResponse(
        Long id,
        String topic,
        String level,
        int requestedWordCount,
        int actualWordCount,
        boolean reviewMode,
        VocabularyLearningSessionStatus status,
        Instant startedAt,
        Instant completedAt,
        List<ItemResponse> items,
        Integer xpEarned,
        Integer nonLaEarned
) {
    public VocabularySessionResponse(
            Long id,
            String topic,
            String level,
            int requestedWordCount,
            int actualWordCount,
            boolean reviewMode,
            VocabularyLearningSessionStatus status,
            Instant startedAt,
            Instant completedAt,
            List<ItemResponse> items) {
        this(id, topic, level, requestedWordCount, actualWordCount, reviewMode, status, startedAt, completedAt, items, null, null);
    }
    public record ItemResponse(
            Long id,
            Long vocabularyId,
            String word,
            String meaning,
            String pronunciationText,
            String exampleSentence,
            String topic,
            String level,
            int itemOrder,
            boolean flipped,
            FlashcardResponse response,
            Instant answeredAt
    ) {
    }
}
