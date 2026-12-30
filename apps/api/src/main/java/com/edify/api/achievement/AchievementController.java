package com.edify.api.achievement;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.edify.api.achievement.dto.AchievementsSummaryResponse;
import com.edify.api.security.CurrentUser;

@RestController
@RequestMapping("/api/v1/me/achievements")
public class AchievementController {

    private final AchievementService achievementService;

    public AchievementController(AchievementService achievementService) {
        this.achievementService = achievementService;
    }

    @GetMapping
    public AchievementsSummaryResponse list(@AuthenticationPrincipal CurrentUser currentUser) {
        return achievementService.evaluateAndSummarize(currentUser.id());
    }
}
