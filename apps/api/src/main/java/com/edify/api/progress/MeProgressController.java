package com.edify.api.progress;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.edify.api.progress.dto.ProgressResponse;
import com.edify.api.security.CurrentUser;

@RestController
@RequestMapping("/api/v1/me")
public class MeProgressController {

    private final ProgressSummaryService progressSummaryService;

    public MeProgressController(ProgressSummaryService progressSummaryService) {
        this.progressSummaryService = progressSummaryService;
    }

    @GetMapping("/progress")
    public ProgressResponse progress(@AuthenticationPrincipal CurrentUser currentUser) {
        return progressSummaryService.getProgress(currentUser.id());
    }
}
