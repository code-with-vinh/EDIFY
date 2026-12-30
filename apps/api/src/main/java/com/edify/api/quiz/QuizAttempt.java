package com.edify.api.quiz;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import com.edify.api.common.ActivityType;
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
@Table(name = "quiz_attempts")
public class QuizAttempt {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Enumerated(EnumType.STRING)
    @Column(name = "activity_type", nullable = false, length = 30)
    private ActivityType activityType;

    @Column(name = "activity_id", nullable = false)
    private Long activityId;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "selected_answers", nullable = false, columnDefinition = "jsonb")
    private Map<String, Long> selectedAnswers = new LinkedHashMap<>();

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(nullable = false, columnDefinition = "jsonb")
    private Map<String, Boolean> correctness = new LinkedHashMap<>();

    @Column(name = "total_questions", nullable = false)
    private int totalQuestions;

    @Column(name = "correct_answers", nullable = false)
    private int correctAnswers;

    @Column(name = "score_percent", nullable = false, precision = 5, scale = 2)
    private BigDecimal scorePercent;

    @Column(name = "submitted_at", nullable = false)
    private Instant submittedAt = Instant.now();

    protected QuizAttempt() {
    }

    public QuizAttempt(
            User user,
            ActivityType activityType,
            Long activityId,
            Map<String, Long> selectedAnswers,
            Map<String, Boolean> correctness,
            int totalQuestions,
            int correctAnswers,
            BigDecimal scorePercent) {
        this.user = user;
        this.activityType = activityType;
        this.activityId = activityId;
        this.selectedAnswers = selectedAnswers;
        this.correctness = correctness;
        this.totalQuestions = totalQuestions;
        this.correctAnswers = correctAnswers;
        this.scorePercent = scorePercent;
    }

    public Long getId() {
        return id;
    }

    public ActivityType getActivityType() {
        return activityType;
    }

    public Long getActivityId() {
        return activityId;
    }

    public int getTotalQuestions() {
        return totalQuestions;
    }

    public int getCorrectAnswers() {
        return correctAnswers;
    }

    public BigDecimal getScorePercent() {
        return scorePercent;
    }

    public Instant getSubmittedAt() {
        return submittedAt;
    }
}
