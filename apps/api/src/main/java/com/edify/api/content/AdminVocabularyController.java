package com.edify.api.content;

import java.util.List;

import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.edify.api.common.PublishStatus;
import com.edify.api.content.dto.VocabularyContentRequest;
import com.edify.api.vocabulary.VocabularyItem;
import com.edify.api.vocabulary.VocabularyItemRepository;
import com.edify.api.vocabulary.VocabularyMapper;
import com.edify.api.vocabulary.dto.VocabularyItemResponse;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/admin/vocabulary")
@Validated
public class AdminVocabularyController {

    private final VocabularyItemRepository vocabularyItemRepository;
    private final VocabularyMapper vocabularyMapper;

    public AdminVocabularyController(VocabularyItemRepository vocabularyItemRepository, VocabularyMapper vocabularyMapper) {
        this.vocabularyItemRepository = vocabularyItemRepository;
        this.vocabularyMapper = vocabularyMapper;
    }

    @GetMapping
    public List<VocabularyItemResponse> list() {
        return vocabularyItemRepository.findAll(Sort.by("id")).stream()
                .map(item -> vocabularyMapper.toResponse(item, false))
                .toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public VocabularyItemResponse create(@Valid @RequestBody VocabularyContentRequest request) {
        VocabularyItem item = vocabularyItemRepository.save(new VocabularyItem(
                request.lessonTitle(),
                request.word(),
                request.meaning(),
                request.pronunciationText(),
                request.exampleSentence(),
                request.exampleSentenceMeaning(),
                request.level(),
                request.topic(),
                PublishStatus.DRAFT));
        item.updateAccessLabel(request.accessLabel());
        return vocabularyMapper.toResponse(item, false);
    }

    @PutMapping("/{id}")
    public VocabularyItemResponse update(@PathVariable Long id, @Valid @RequestBody VocabularyContentRequest request) {
        VocabularyItem item = vocabularyItemRepository.findById(id).orElseThrow();
        ensureDraft(item.getPublishStatus());
        item.updateDraft(
                request.lessonTitle(),
                request.word(),
                request.meaning(),
                request.pronunciationText(),
                request.exampleSentence(),
                request.exampleSentenceMeaning(),
                request.level(),
                request.topic());
        item.updateAccessLabel(request.accessLabel());
        return vocabularyMapper.toResponse(item, false);
    }

    private void ensureDraft(PublishStatus status) {
        if (status != PublishStatus.DRAFT) {
            throw new IllegalArgumentException("Only draft content can be updated");
        }
    }
}
