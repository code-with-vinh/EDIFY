package com.edify.api.vocabulary;

import org.springframework.stereotype.Component;

import com.edify.api.vocabulary.dto.VocabularyItemResponse;

@Component
public class VocabularyMapper {

    public VocabularyItemResponse toResponse(VocabularyItem item, boolean learned) {
        return toResponse(item, learned, false, true);
    }

    public VocabularyItemResponse toResponse(VocabularyItem item, boolean learned, boolean includeDetails) {
        return toResponse(item, learned, false, includeDetails);
    }

    public VocabularyItemResponse toResponse(VocabularyItem item, boolean learned, boolean bookmarked, boolean accessible) {
        return new VocabularyItemResponse(
                item.getId(),
                item.getLessonTitle(),
                item.getWord(),
                accessible ? item.getMeaning() : null,
                item.getPronunciationText(),
                accessible ? item.getExampleSentence() : null,
                accessible ? item.getExampleSentenceMeaning() : null,
                item.getLevel(),
                item.getTopic(),
                learned,
                learned,
                bookmarked,
                accessible,
                item.getAccessLabel(),
                item.getAccessLabel(),
                item.getPublishStatus());
    }
}
