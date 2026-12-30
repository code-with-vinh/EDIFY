package com.edify.api.personalization;

import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;

import com.edify.api.user.User;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "learner_preferences")
public class LearnerPreference {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false, unique = true)
    private User user;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private LearnerLevel level;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 50)
    private LearningGoal goal;

    @Enumerated(EnumType.STRING)
    @Column(name = "daily_target_type", nullable = false, length = 20)
    private DailyTargetType dailyTargetType;

    @Column(name = "daily_target_value", nullable = false)
    private int dailyTargetValue;

    @Column(length = 80)
    private String timezone;

    @Column(name = "focus_areas", columnDefinition = "text")
    private String focusAreas;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    protected LearnerPreference() {
    }

    public LearnerPreference(User user) {
        this.user = user;
    }

    public void update(LearnerLevel level, List<LearningGoal> focusAreas, DailyTargetType targetType, int targetValue, String timezone) {
        this.level = level;
        this.goal = firstFocus(focusAreas);
        this.focusAreas = serializeFocusAreas(focusAreas);
        this.dailyTargetType = targetType;
        this.dailyTargetValue = targetValue;
        if (timezone != null && !timezone.isBlank()) {
            this.timezone = timezone;
        }
        this.updatedAt = Instant.now();
    }

    public Long getId() { return id; }
    public LearnerLevel getLevel() { return level; }
    public LearningGoal getGoal() { return goal; }
    public List<LearningGoal> getFocusAreas() {
        if (focusAreas == null || focusAreas.isBlank()) {
            return goal == null ? List.of() : List.of(goal);
        }
        List<LearningGoal> parsed = Arrays.stream(focusAreas.split(","))
                .map(String::trim)
                .filter(value -> !value.isBlank())
                .map(this::parseFocusArea)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        return parsed.isEmpty() && goal != null ? List.of(goal) : parsed;
    }
    public DailyTargetType getDailyTargetType() { return dailyTargetType; }
    public int getDailyTargetValue() { return dailyTargetValue; }
    public String getTimezone() { return timezone; }
    public Instant getUpdatedAt() { return updatedAt; }

    private LearningGoal firstFocus(List<LearningGoal> areas) {
        if (areas == null || areas.isEmpty()) {
            return goal;
        }
        return areas.get(0);
    }

    private String serializeFocusAreas(List<LearningGoal> areas) {
        if (areas == null || areas.isEmpty()) {
            return goal == null ? null : goal.name();
        }
        return areas.stream()
                .filter(Objects::nonNull)
                .distinct()
                .map(Enum::name)
                .reduce((left, right) -> left + "," + right)
                .orElse(null);
    }

    private LearningGoal parseFocusArea(String value) {
        try {
            return LearningGoal.valueOf(value);
        } catch (IllegalArgumentException exception) {
            return null;
        }
    }
}
