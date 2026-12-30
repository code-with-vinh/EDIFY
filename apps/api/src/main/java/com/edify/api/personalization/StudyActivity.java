package com.edify.api.personalization;

import java.time.Instant;
import java.time.LocalDate;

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
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "study_activities")
public class StudyActivity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Enumerated(EnumType.STRING)
    @Column(name = "activity_type", nullable = false, length = 40)
    private LearningActivityType activityType;

    @Enumerated(EnumType.STRING)
    @Column(name = "content_type", length = 30)
    private PersonalizationContentType contentType;

    @Column(name = "content_id")
    private Long contentId;

    @Enumerated(EnumType.STRING)
    @Column(name = "module", length = 30)
    private LearningModule module;

    @Column(name = "target_title")
    private String targetTitle;

    @Column(name = "summary", columnDefinition = "text")
    private String summary;

    @Column(name = "score")
    private java.math.BigDecimal score;

    @Column(name = "metadata_json", columnDefinition = "text")
    private String metadataJson;

    private Integer quantity;

    @Column(name = "duration_minutes")
    private Integer durationMinutes;

    @Column(name = "activity_date", nullable = false)
    private LocalDate activityDate;

    @Column(name = "occurred_at", nullable = false)
    private Instant occurredAt = Instant.now();

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    protected StudyActivity() {
    }

    public StudyActivity(User user, StudyActivityType activityType, PersonalizationContentType contentType, Long contentId, Integer quantity, Integer durationMinutes, LocalDate activityDate) {
        this(
                user,
                toLearningActivityType(activityType),
                toModule(contentType),
                contentType,
                contentId,
                quantity,
                durationMinutes,
                activityDate);
    }

    public StudyActivity(User user, LearningActivityType activityType, LearningModule module, PersonalizationContentType contentType, Long contentId, Integer quantity, Integer durationMinutes, LocalDate activityDate) {
        this.user = user;
        this.activityType = activityType;
        this.module = module;
        this.contentType = contentType;
        this.contentId = contentId;
        this.quantity = quantity;
        this.durationMinutes = durationMinutes;
        this.activityDate = activityDate;
    }

    public StudyActivity(
            User user,
            LearningActivityType activityType,
            LearningModule module,
            PersonalizationContentType contentType,
            Long contentId,
            String targetTitle,
            String summary,
            java.math.BigDecimal score,
            String metadataJson,
            Integer quantity,
            Integer durationMinutes,
            LocalDate activityDate) {
        this(user, activityType, module, contentType, contentId, quantity, durationMinutes, activityDate);
        this.targetTitle = targetTitle;
        this.summary = summary;
        this.score = score;
        this.metadataJson = metadataJson;
    }

    public Long getId() { return id; }
    public LearningActivityType getActivityType() { return activityType; }
    public PersonalizationContentType getContentType() { return contentType; }
    public Long getContentId() { return contentId; }
    public LearningModule getModule() { return module; }
    public String getTargetTitle() { return targetTitle; }
    public String getSummary() { return summary; }
    public java.math.BigDecimal getScore() { return score; }
    public String getMetadataJson() { return metadataJson; }
    public Integer getQuantity() { return quantity; }
    public LocalDate getActivityDate() { return activityDate; }
    public Instant getCreatedAt() { return createdAt; }

    private static LearningActivityType toLearningActivityType(StudyActivityType activityType) {
        return switch (activityType) {
            case VOCABULARY_LEARNED -> LearningActivityType.VOCABULARY_LEARNED;
            case VOCABULARY_REVIEWED -> LearningActivityType.VOCABULARY_REVIEWED;
            case LESSON_COMPLETED -> LearningActivityType.GRAMMAR_LESSON_COMPLETED;
            case QUIZ_ATTEMPTED -> LearningActivityType.QUIZ_SUBMITTED;
            case READING_ATTEMPTED -> LearningActivityType.READING_SUBMITTED;
            case LISTENING_ATTEMPTED -> LearningActivityType.LISTENING_SUBMITTED;
        };
    }

    private static LearningModule toModule(PersonalizationContentType contentType) {
        if (contentType == null) {
            return null;
        }
        return switch (contentType) {
            case VOCABULARY -> LearningModule.VOCABULARY;
            case GRAMMAR -> LearningModule.GRAMMAR;
            case LISTENING -> LearningModule.LISTENING;
            case READING -> LearningModule.READING;
            case QUIZ -> LearningModule.QUIZ;
        };
    }
}
