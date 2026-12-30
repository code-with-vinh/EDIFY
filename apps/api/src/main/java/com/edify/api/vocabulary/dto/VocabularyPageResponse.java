package com.edify.api.vocabulary.dto;

import java.util.List;

public record VocabularyPageResponse(
        List<VocabularyItemResponse> content,
        int page,
        int size,
        long totalElements,
        int totalPages,
        boolean first,
        boolean last
) {
}
