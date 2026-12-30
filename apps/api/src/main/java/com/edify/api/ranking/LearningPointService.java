package com.edify.api.ranking;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.edify.api.user.User;
import com.edify.api.user.UserRepository;

@Service
public class LearningPointService {

    private final LearningPointEventRepository eventRepository;
    private final UserRepository userRepository;
    private final LearningPointRules rules;
    private final RankingPeriodService periodService;

    public LearningPointService(
            LearningPointEventRepository eventRepository,
            UserRepository userRepository,
            LearningPointRules rules,
            RankingPeriodService periodService) {
        this.eventRepository = eventRepository;
        this.userRepository = userRepository;
        this.rules = rules;
        this.periodService = periodService;
    }

    @Transactional
    public Optional<LearningPointEvent> award(
            UUID userId,
            SourceType sourceType,
            Long sourceId,
            RankingActivityType activityType,
            BigDecimal score,
            String metadataJson) {
        return awardEvents(userId, sourceType, sourceId, activityType, score, metadataJson).stream()
                .findFirst();
    }

    @Transactional
    public List<LearningPointEvent> awardEvents(
            UUID userId,
            SourceType sourceType,
            Long sourceId,
            RankingActivityType activityType,
            BigDecimal score,
            String metadataJson) {
        Instant now = Instant.now();
        Optional<LearningPointEvent> event = createAward(userId, sourceType, sourceId, activityType, score, now, metadataJson);
        if (event.isEmpty()) {
            return List.of();
        }

        List<LearningPointEvent> events = new ArrayList<>();
        events.add(event.get());
        createAward(
                        userId,
                        SourceType.STREAK_BONUS,
                        null,
                        RankingActivityType.DAILY_STREAK_BONUS,
                        null,
                        now,
                        "{\"reason\":\"daily_streak\"}")
                .ifPresent(events::add);
        return events;
    }

    private Optional<LearningPointEvent> createAward(
            UUID userId,
            SourceType sourceType,
            Long sourceId,
            RankingActivityType activityType,
            BigDecimal score,
            Instant occurredAt,
            String metadataJson) {
        LocalDate eventDate = periodService.eventDate(occurredAt);
        LocalDate eventWeek = periodService.eventWeek(occurredAt);
        String key = deduplicationKey(userId, sourceType, sourceId, activityType, eventDate);
        if (eventRepository.findByDeduplicationKey(key).isPresent()) {
            return Optional.empty();
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("Current user was not found"));
        int points = rules.basePoints(activityType) + rules.scoreBonus(score);
        try {
            return Optional.of(eventRepository.save(new LearningPointEvent(
                    user,
                    sourceType,
                    sourceId,
                    activityType,
                    points,
                    score,
                    eventDate,
                    eventWeek,
                    occurredAt,
                    metadataJson,
                    key)));
        } catch (DataIntegrityViolationException duplicate) {
            return Optional.empty();
        }
    }

    public String deduplicationKey(
            UUID userId,
            SourceType sourceType,
            Long sourceId,
            RankingActivityType activityType,
            LocalDate eventDate) {
        String normalizedSourceId = sourceId == null ? eventDate.toString() : String.valueOf(sourceId);
        String datePart = sourceId == null ? "|date:" + eventDate : "";
        return "user:%s|source:%s:%s|activity:%s%s".formatted(
                userId,
                sourceType,
                normalizedSourceId,
                activityType,
                datePart);
    }
}
