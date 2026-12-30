package com.edify.api.ranking;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.edify.api.friendship.FriendshipService;
import com.edify.api.personalization.StudyActivityService;
import com.edify.api.ranking.dto.LeaderboardEntryResponse;
import com.edify.api.ranking.dto.RankingActivityResponse;
import com.edify.api.ranking.dto.RankingSummaryResponse;

@Service
public class RankingSummaryService {

    private final RankingService rankingService;
    private final LearningPointEventRepository eventRepository;
    private final FriendshipService friendshipService;
    private final StudyActivityService studyActivityService;
    private final RankingPeriodService periodService;
    private final LevelService levelService;

    public RankingSummaryService(
            RankingService rankingService,
            LearningPointEventRepository eventRepository,
            FriendshipService friendshipService,
            StudyActivityService studyActivityService,
            RankingPeriodService periodService,
            LevelService levelService) {
        this.rankingService = rankingService;
        this.eventRepository = eventRepository;
        this.friendshipService = friendshipService;
        this.studyActivityService = studyActivityService;
        this.periodService = periodService;
        this.levelService = levelService;
    }

    @Transactional(readOnly = true)
    public RankingSummaryResponse summary(UUID userId) {
        LocalDate today = periodService.today();
        LocalDate week = periodService.currentWeek();
        var dailyGlobal = rankingService.global(userId, RankingPeriod.DAILY, today, 20);
        var weeklyGlobal = rankingService.global(userId, RankingPeriod.WEEKLY, week, 20);
        var dailyFriends = rankingService.friends(userId, RankingPeriod.DAILY, today, 20);
        var weeklyFriends = rankingService.friends(userId, RankingPeriod.WEEKLY, week, 20);

        int todayPoints = rankingService.pointsFor(userId, RankingPeriod.DAILY, today);
        int weeklyPoints = rankingService.pointsFor(userId, RankingPeriod.WEEKLY, week);
        int totalPoints = rankingService.totalPoints(userId);
        LevelInfo levelInfo = levelService.forXp(totalPoints);

        return new RankingSummaryResponse(
                todayPoints,
                todayPoints,
                rank(dailyGlobal.currentStudent()),
                rank(dailyFriends.currentStudent()),
                weeklyPoints,
                weeklyPoints,
                rank(weeklyGlobal.currentStudent()),
                rank(weeklyFriends.currentStudent()),
                studyActivityService == null ? 0 : studyActivityService.currentStreak(userId),
                totalPoints,
                totalPoints,
                rank(dailyGlobal.currentStudent()),
                rank(weeklyGlobal.currentStudent()),
                friendshipService.acceptedFriendIds(userId).size(),
                Math.toIntExact(friendshipService.pendingReceivedCount(userId)),
                levelInfo.level(),
                levelInfo.levelXp(),
                levelInfo.levelXpTarget(),
                eventRepository.findTop10ByUserIdOrderByOccurredAtDesc(userId).stream()
                        .map(event -> new RankingActivityResponse(
                                event.getActivityType(),
                                event.getPoints(),
                                event.getPoints(),
                                event.getSourceType().name(),
                                event.getOccurredAt()))
                        .toList());
    }

    private Integer rank(LeaderboardEntryResponse entry) {
        return entry == null ? null : entry.rankPosition();
    }
}
