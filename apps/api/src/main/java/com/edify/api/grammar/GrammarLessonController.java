package com.edify.api.grammar;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.edify.api.grammar.dto.GrammarLessonResponse;
import com.edify.api.grammar.dto.GrammarLessonSummaryResponse;
import com.edify.api.security.CurrentUser;
import com.edify.api.currency.RewardOutcome;

@RestController
@RequestMapping("/api/v1/grammar-lessons")
public class GrammarLessonController {

    private final GrammarLessonService grammarLessonService;

    public GrammarLessonController(GrammarLessonService grammarLessonService) {
        this.grammarLessonService = grammarLessonService;
    }

    @GetMapping
    public List<GrammarLessonSummaryResponse> list(
            @AuthenticationPrincipal CurrentUser currentUser,
            @RequestParam(required = false) String level,
            @RequestParam(required = false) String topic) {
        return grammarLessonService.list(currentUser.id(), level, topic);
    }

    @GetMapping("/{id}")
    public GrammarLessonResponse get(
            @AuthenticationPrincipal CurrentUser currentUser,
            @PathVariable Long id) {
        return grammarLessonService.get(currentUser.id(), id);
    }

    @PostMapping("/{id}/complete")
    public RewardOutcome complete(
            @AuthenticationPrincipal CurrentUser currentUser,
            @PathVariable Long id) {
        return grammarLessonService.complete(currentUser.id(), id);
    }
}
