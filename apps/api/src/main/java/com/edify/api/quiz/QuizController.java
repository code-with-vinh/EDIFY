package com.edify.api.quiz;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.edify.api.common.Skill;
import com.edify.api.question.dto.AttemptRequest;
import com.edify.api.question.dto.AttemptResponse;
import com.edify.api.quiz.dto.QuizResponse;
import com.edify.api.quiz.dto.QuizSummaryResponse;
import com.edify.api.security.CurrentUser;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/quizzes")
@Validated
public class QuizController {

    private final QuizService quizService;

    public QuizController(QuizService quizService) {
        this.quizService = quizService;
    }

    @GetMapping
    public List<QuizSummaryResponse> list(
            @AuthenticationPrincipal CurrentUser currentUser,
            @RequestParam(required = false) Skill skill,
            @RequestParam(required = false) String topic) {
        return quizService.list(currentUser.id(), skill, topic);
    }

    @GetMapping("/{id}")
    public QuizResponse get(
            @AuthenticationPrincipal CurrentUser currentUser,
            @PathVariable Long id) {
        return quizService.get(currentUser.id(), id);
    }

    @PostMapping("/{id}/attempts")
    @ResponseStatus(HttpStatus.CREATED)
    public AttemptResponse submitAttempt(
            @AuthenticationPrincipal CurrentUser currentUser,
            @PathVariable Long id,
            @Valid @RequestBody AttemptRequest request) {
        return quizService.submitAttempt(currentUser.id(), id, request);
    }
}
