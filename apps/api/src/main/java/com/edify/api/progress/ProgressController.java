package com.edify.api.progress;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.security.core.annotation.AuthenticationPrincipal;

import com.edify.api.practice.PracticeQuestionRepository;
import com.edify.api.practice.PracticeSkill;
import com.edify.api.progress.dto.ProgressResponse;
import com.edify.api.security.CurrentUser;
import com.edify.api.vocabulary.VocabularyItemRepository;
import com.edify.api.personalization.LearningActivityType;
import com.edify.api.personalization.LearningModule;
import com.edify.api.personalization.StudyActivityService;

@RestController
@RequestMapping("/api/v1/progress")
public class ProgressController {

    private final VocabularyItemRepository vocabularyRepository;
    private final PracticeQuestionRepository questionRepository;
    private final ProgressSummaryService progressSummaryService;
    private final StudyActivityService studyActivityService;

    public ProgressController(
            VocabularyItemRepository vocabularyRepository,
            PracticeQuestionRepository questionRepository,
            ProgressSummaryService progressSummaryService,
            StudyActivityService studyActivityService) {
        this.vocabularyRepository = vocabularyRepository;
        this.questionRepository = questionRepository;
        this.progressSummaryService = progressSummaryService;
        this.studyActivityService = studyActivityService;
    }

    @GetMapping("/overview")
    public ProgressOverviewResponse overview() {
        return new ProgressOverviewResponse(
                vocabularyRepository.count(),
                questionRepository.countBySkill(PracticeSkill.READING),
                questionRepository.countBySkill(PracticeSkill.LISTENING),
                35,
                4,
                "General English Foundation",
                "B1");
    }

    @GetMapping("/me")
    public ProgressResponse currentProgress(@AuthenticationPrincipal CurrentUser currentUser) {
        studyActivityService.record(
                currentUser.id(),
                LearningActivityType.PROGRESS_VIEWED,
                LearningModule.PROGRESS,
                null,
                null,
                "Progress",
                "Viewed learning progress",
                null,
                null);
        return progressSummaryService.getProgress(currentUser.id());
    }
}
