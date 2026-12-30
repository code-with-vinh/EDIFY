package com.edify.api.vocabulary.dto;

import java.util.List;

import com.edify.api.vocabulary.VocabularyQuizDirection;
import com.edify.api.vocabulary.VocabularyQuizWordSource;

public record VocabularyQuizOptionsResponse(
        List<VocabularyQuizDirection> directions,
        List<String> wordTypes,
        List<String> levels,
        List<String> topics,
        List<VocabularyQuizWordSource> wordSources,
        List<Integer> wordCounts
) {
}
