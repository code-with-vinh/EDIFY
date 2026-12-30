package com.edify.api.ranking;

import java.time.LocalDate;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.edify.api.ranking.dto.LeaderboardResponse;
import com.edify.api.ranking.dto.RankingSummaryResponse;
import com.edify.api.security.CurrentUser;

@RestController
@RequestMapping("/api/v1")
public class RankingController {

    private final RankingService rankingService;
    private final RankingSummaryService rankingSummaryService;

    public RankingController(RankingService rankingService, RankingSummaryService rankingSummaryService) {
        this.rankingService = rankingService;
        this.rankingSummaryService = rankingSummaryService;
    }

    @GetMapping("/leaderboard/global")
    public LeaderboardResponse global(
            @AuthenticationPrincipal CurrentUser currentUser,
            @RequestParam(defaultValue = "DAILY") RankingPeriod period,
            @RequestParam(required = false) LocalDate periodKey,
            @RequestParam(defaultValue = "20") int limit) {
        return rankingService.global(currentUser.id(), period, periodKey, normalizedLimit(limit));
    }

    @GetMapping("/leaderboard/friends")
    public LeaderboardResponse friends(
            @AuthenticationPrincipal CurrentUser currentUser,
            @RequestParam(defaultValue = "DAILY") RankingPeriod period,
            @RequestParam(required = false) LocalDate periodKey,
            @RequestParam(defaultValue = "20") int limit) {
        return rankingService.friends(currentUser.id(), period, periodKey, normalizedLimit(limit));
    }

    @GetMapping("/me/ranking-summary")
    public RankingSummaryResponse summary(@AuthenticationPrincipal CurrentUser currentUser) {
        return rankingSummaryService.summary(currentUser.id());
    }

    private int normalizedLimit(int limit) {
        return Math.min(Math.max(limit, 1), 100);
    }
}
