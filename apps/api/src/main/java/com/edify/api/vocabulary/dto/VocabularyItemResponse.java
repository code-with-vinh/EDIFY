package com.edify.api.vocabulary.dto;

import com.edify.api.common.AccessLabel;
import com.edify.api.common.PublishStatus;

public record VocabularyItemResponse(
        Long id,
        String lessonTitle,
        String word,
        String meaning,
        String pronunciationText,
        String exampleSentence,
        String exampleSentenceMeaning,
        String level,
        String topic,
        boolean learned,
        boolean isLearned,
        boolean isBookmarked,
        boolean isAccessible,
        AccessLabel accessType,
        AccessLabel accessLabel,
        PublishStatus publishStatus
) {
}
