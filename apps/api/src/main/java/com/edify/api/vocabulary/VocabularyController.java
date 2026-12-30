package com.edify.api.vocabulary;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.edify.api.security.CurrentUser;
import com.edify.api.common.AccessLabel;
import com.edify.api.vocabulary.dto.VocabularyFilterOptionsResponse;
import com.edify.api.vocabulary.dto.VocabularyItemResponse;

@RestController
@RequestMapping("/api/v1/vocabulary")
public class VocabularyController {

    private final VocabularyService vocabularyService;

    public VocabularyController(VocabularyService vocabularyService) {
        this.vocabularyService = vocabularyService;
    }

    @GetMapping
    public Object listVocabulary(
            @AuthenticationPrincipal CurrentUser currentUser,
            @RequestParam(required = false) String level,
            @RequestParam(required = false) String topic,
            @RequestParam(required = false) Boolean learned,
            @RequestParam(required = false) AccessLabel accessType,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size) {
        if (page != null || size != null) {
            return vocabularyService.page(
                    currentUser.id(),
                    level,
                    topic,
                    learned,
                    accessType,
                    page == null ? 0 : page,
                    size == null ? 12 : size);
        }
        return vocabularyService.list(currentUser.id(), level, topic, learned, accessType);
    }

    @GetMapping("/filters")
    public VocabularyFilterOptionsResponse filterOptions(@AuthenticationPrincipal CurrentUser currentUser) {
        return vocabularyService.filterOptions(currentUser.id());
    }

    @GetMapping("/{id}")
    public VocabularyItemResponse getVocabulary(
            @AuthenticationPrincipal CurrentUser currentUser,
            @PathVariable Long id) {
        return vocabularyService.getDetail(currentUser.id(), id);
    }

    @PostMapping("/{id}/learned")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void markLearned(
            @AuthenticationPrincipal CurrentUser currentUser,
            @PathVariable Long id) {
        vocabularyService.markLearned(currentUser.id(), id);
    }
}
