package com.edify.api.vocabulary.dto;

import java.util.List;

public record VocabularyFilterOptionsResponse(
        List<String> levels,
        List<String> topics
) {
}
