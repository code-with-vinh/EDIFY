package com.edify.api.ranking;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.edify.api.avatar.AvatarMapper;
import com.edify.api.avatar.UserAvatarEquipmentRepository;
import com.edify.api.avatar.dto.AvatarEquipmentResponse;
import com.edify.api.friendship.FriendshipService;
import com.edify.api.ranking.dto.LeaderboardEntryResponse;
import com.edify.api.ranking.dto.LeaderboardResponse;
import com.edify.api.user.User;
import com.edify.api.user.UserRepository;

@Service
public class RankingService {

    private static final String TIMEZONE = RankingPeriodService.RANKING_ZONE.getId();

    private final LearningPointEventRepository eventRepository;
    private final UserRepository userRepository;
    private final FriendshipService friendshipService;
    private final RankingPeriodService periodService;
    private final UserAvatarEquipmentRepository avatarEquipmentRepository;
    private final AvatarMapper avatarMapper;

    public RankingService(
            LearningPointEventRepository eventRepository,
            UserRepository userRepository,
            FriendshipService friendshipService,
            RankingPeriodService periodService,
            UserAvatarEquipmentRepository avatarEquipmentRepository,
            AvatarMapper avatarMapper) {
        this.eventRepository = eventRepository;
        this.userRepository = userRepository;
        this.friendshipService = friendshipService;
        this.periodService = periodService;
        this.avatarEquipmentRepository = avatarEquipmentRepository;
        this.avatarMapper = avatarMapper;
    }

    @Transactional(readOnly = true)
    public LeaderboardResponse global(UUID currentUserId, RankingPeriod period, LocalDate periodKey, int limit) {
        LocalDate key = resolvedPeriodKey(period, periodKey);
        List<LearningPointEvent> events = events(period, key);
        List<LeaderboardEntryResponse> ranked = rank(currentUserId, period, events, Set.of(), false);
        List<LeaderboardEntryResponse> entries = ranked.stream().limit(limit).toList();
        LeaderboardEntryResponse current = ranked.stream()
                .filter(LeaderboardEntryResponse::currentStudent)
                .findFirst()
                .orElse(null);
        return new LeaderboardResponse(LeaderboardScope.GLOBAL, period, key, TIMEZONE, entries, current, false);
    }

    @Transactional(readOnly = true)
    public LeaderboardResponse friends(UUID currentUserId, RankingPeriod period, LocalDate periodKey, int limit) {
        LocalDate key = resolvedPeriodKey(period, periodKey);
        List<UUID> friendIds = friendshipService.acceptedFriendIds(currentUserId);
        Set<UUID> allowed = new HashSet<>(friendIds);
        allowed.add(currentUserId);
        List<LearningPointEvent> periodEvents = events(period, key).stream()
                .filter(event -> allowed.contains(event.getUser().getId()))
                .toList();
        List<LeaderboardEntryResponse> ranked = rank(currentUserId, period, periodEvents, Set.of(currentUserId), true);
        List<LeaderboardEntryResponse> entries = ranked.stream().limit(limit).toList();
        LeaderboardEntryResponse current = ranked.stream()
                .filter(LeaderboardEntryResponse::currentStudent)
                .findFirst()
                .orElseGet(() -> zeroCurrentStudent(currentUserId, period));
        if (ranked.stream().noneMatch(LeaderboardEntryResponse::currentStudent)) {
            entries = withCurrent(entries, current, limit);
        }
        return new LeaderboardResponse(LeaderboardScope.FRIENDS, period, key, TIMEZONE, entries, current, !friendIds.isEmpty());
    }

    @Transactional(readOnly = true)
    public int pointsFor(UUID userId, RankingPeriod period, LocalDate periodKey) {
        return events(period, resolvedPeriodKey(period, periodKey)).stream()
                .filter(event -> event.getUser().getId().equals(userId))
                .mapToInt(LearningPointEvent::getPoints)
                .sum();
    }

    @Transactional(readOnly = true)
    public int totalPoints(UUID userId) {
        return eventRepository.findByUserIdOrderByOccurredAtDesc(userId).stream()
                .mapToInt(LearningPointEvent::getPoints)
                .sum();
    }

    public LocalDate resolvedPeriodKey(RankingPeriod period, LocalDate periodKey) {
        if (periodKey != null) {
            return period == RankingPeriod.WEEKLY ? periodService.weekStart(periodKey) : periodKey;
        }
        return period == RankingPeriod.WEEKLY ? periodService.currentWeek() : periodService.today();
    }

    private List<LearningPointEvent> events(RankingPeriod period, LocalDate key) {
        return period == RankingPeriod.WEEKLY
                ? eventRepository.findByEventWeek(key)
                : eventRepository.findByEventDate(key);
    }

    private List<LeaderboardEntryResponse> rank(
            UUID currentUserId,
            RankingPeriod period,
            List<LearningPointEvent> events,
            Set<UUID> forceIncludeUserIds,
            boolean friendScope) {
        Map<UUID, Aggregate> aggregates = events.stream()
                .filter(event -> event.getPoints() > 0)
                .collect(Collectors.groupingBy(
                        event -> event.getUser().getId(),
                        LinkedHashMap::new,
                        Collectors.collectingAndThen(Collectors.toList(), Aggregate::from)));

        forceIncludeUserIds.forEach(userId -> aggregates.putIfAbsent(userId, Aggregate.zero()));

        Map<UUID, User> users = userRepository.findAllById(aggregates.keySet()).stream()
                .collect(Collectors.toMap(User::getId, Function.identity()));
        Map<UUID, List<AvatarEquipmentResponse>> equipmentByUser = avatarEquipmentRepository.findByUserIdIn(users.keySet()).stream()
                .collect(Collectors.groupingBy(
                        equipment -> equipment.getUser().getId(),
                        Collectors.mapping(avatarMapper::toEquipmentResponse, Collectors.toList())));
        List<Map.Entry<UUID, Aggregate>> ordered = new ArrayList<>(aggregates.entrySet());
        ordered.sort(Map.Entry.<UUID, Aggregate>comparingByValue(Aggregate.comparator()).thenComparing(entry -> entry.getKey().toString()));

        List<LeaderboardEntryResponse> result = new ArrayList<>();
        int position = 1;
        for (Map.Entry<UUID, Aggregate> entry : ordered) {
            User user = users.get(entry.getKey());
            if (user == null) {
                continue;
            }
            Aggregate aggregate = entry.getValue();
            Integer rank = aggregate.points() == 0 && friendScope ? null : position;
            result.add(LeaderboardMapper.toEntry(
                    user,
                    rank,
                    aggregate.points(),
                    aggregate.completedActivities(),
                    period == RankingPeriod.WEEKLY ? aggregate.activeDays() : null,
                    null,
                    aggregate.achievementTime(),
                    equipmentByUser.getOrDefault(user.getId(), List.of()),
                    currentUserId));
            if (aggregate.points() > 0 || !friendScope) {
                position += 1;
            }
        }
        return result;
    }

    private LeaderboardEntryResponse zeroCurrentStudent(UUID currentUserId, RankingPeriod period) {
        User user = userRepository.findById(currentUserId)
                .orElseThrow(() -> new IllegalArgumentException("Current user was not found"));
        List<AvatarEquipmentResponse> equipment = avatarEquipmentRepository.findByUserId(currentUserId).stream()
                .map(avatarMapper::toEquipmentResponse)
                .toList();
        return LeaderboardMapper.toEntry(user, null, 0, 0, period == RankingPeriod.WEEKLY ? 0 : null, null, null, equipment, currentUserId);
    }

    private List<LeaderboardEntryResponse> withCurrent(
            List<LeaderboardEntryResponse> entries,
            LeaderboardEntryResponse current,
            int limit) {
        List<LeaderboardEntryResponse> withCurrent = new ArrayList<>(entries);
        if (withCurrent.stream().noneMatch(LeaderboardEntryResponse::currentStudent)) {
            withCurrent.add(current);
        }
        return withCurrent.stream().limit(Math.max(limit, withCurrent.size())).toList();
    }

    private record Aggregate(
            int points,
            int completedActivities,
            int activeDays,
            Instant achievementTime
    ) {
        static Aggregate from(List<LearningPointEvent> events) {
            int points = events.stream().mapToInt(LearningPointEvent::getPoints).sum();
            int completed = (int) events.stream()
                    .filter(event -> event.getActivityType() != RankingActivityType.DAILY_STREAK_BONUS)
                    .count();
            int activeDays = (int) events.stream().map(LearningPointEvent::getEventDate).distinct().count();
            Instant achievementTime = events.stream()
                    .map(LearningPointEvent::getOccurredAt)
                    .max(Comparator.naturalOrder())
                    .orElse(null);
            return new Aggregate(points, completed, activeDays, achievementTime);
        }

        static Aggregate zero() {
            return new Aggregate(0, 0, 0, null);
        }

        static Comparator<Aggregate> comparator() {
            return Comparator.comparingInt(Aggregate::points).reversed()
                    .thenComparing(Aggregate::achievementTime, Comparator.nullsLast(Comparator.naturalOrder()))
                    .thenComparing(Comparator.comparingInt(Aggregate::completedActivities).reversed());
        }
    }
}
