package com.edify.api.vocabulary.dto;

import com.edify.api.vocabulary.VocabularyQuizDirection;

public record RetryWrongWordsRequest(
        VocabularyQuizDirection direction,
        Boolean includeAllWords
) {
}
