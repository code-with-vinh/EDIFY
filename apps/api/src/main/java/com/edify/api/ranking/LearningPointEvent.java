package com.edify.api.ranking;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

import com.edify.api.user.User;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "learning_point_events")
public class LearningPointEvent {

    @Id
    @GeneratedValue
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Enumerated(EnumType.STRING)
    @Column(name = "source_type", nullable = false, length = 50)
    private SourceType sourceType;

    @Column(name = "source_id")
    private Long sourceId;

    @Enumerated(EnumType.STRING)
    @Column(name = "activity_type", nullable = false, length = 60)
    private RankingActivityType activityType;

    @Column(nullable = false)
    private int points;

    @Column(precision = 6, scale = 2)
    private BigDecimal score;

    @Column(name = "event_date", nullable = false)
    private LocalDate eventDate;

    @Column(name = "event_week", nullable = false)
    private LocalDate eventWeek;

    @Column(name = "occurred_at", nullable = false)
    private Instant occurredAt;

    @Column(name = "metadata_json", columnDefinition = "text")
    private String metadataJson;

    @Column(name = "deduplication_key", nullable = false, unique = true, length = 255)
    private String deduplicationKey;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    protected LearningPointEvent() {
    }

    public LearningPointEvent(
            User user,
            SourceType sourceType,
            Long sourceId,
            RankingActivityType activityType,
            int points,
            BigDecimal score,
            LocalDate eventDate,
            LocalDate eventWeek,
            Instant occurredAt,
            String metadataJson,
            String deduplicationKey) {
        this.user = user;
        this.sourceType = sourceType;
        this.sourceId = sourceId;
        this.activityType = activityType;
        this.points = points;
        this.score = score;
        this.eventDate = eventDate;
        this.eventWeek = eventWeek;
        this.occurredAt = occurredAt;
        this.metadataJson = metadataJson;
        this.deduplicationKey = deduplicationKey;
    }

    public Long getId() {
        return id;
    }

    public User getUser() {
        return user;
    }

    public SourceType getSourceType() {
        return sourceType;
    }

    public Long getSourceId() {
        return sourceId;
    }

    public RankingActivityType getActivityType() {
        return activityType;
    }

    public int getPoints() {
        return points;
    }

    public BigDecimal getScore() {
        return score;
    }

    public LocalDate getEventDate() {
        return eventDate;
    }

    public LocalDate getEventWeek() {
        return eventWeek;
    }

    public Instant getOccurredAt() {
        return occurredAt;
    }

    public String getMetadataJson() {
        return metadataJson;
    }

    public String getDeduplicationKey() {
        return deduplicationKey;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
