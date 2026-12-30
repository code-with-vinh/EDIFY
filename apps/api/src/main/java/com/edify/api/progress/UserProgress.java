package com.edify.api.progress;

import java.math.BigDecimal;
import java.time.Instant;

import com.edify.api.common.ModuleType;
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
import jakarta.persistence.UniqueConstraint;

@Entity
@Table(
        name = "user_progress",
        uniqueConstraints = @UniqueConstraint(name = "uq_user_progress_module", columnNames = {"user_id", "module_type"})
)
public class UserProgress {

    @Id
    @GeneratedValue
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Enumerated(EnumType.STRING)
    @Column(name = "module_type", nullable = false, length = 30)
    private ModuleType moduleType;

    @Column(name = "learned_vocabulary_count", nullable = false)
    private int learnedVocabularyCount;

    @Column(name = "completed_lesson_count", nullable = false)
    private int completedLessonCount;

    @Column(name = "total_published_lesson_count", nullable = false)
    private int totalPublishedLessonCount;

    @Column(name = "module_completion_percent", nullable = false, precision = 5, scale = 2)
    private BigDecimal moduleCompletionPercent = BigDecimal.ZERO;

    @Column(name = "last_activity_at")
    private Instant lastActivityAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    protected UserProgress() {
    }

    public UserProgress(
            User user,
            ModuleType moduleType,
            int learnedVocabularyCount,
            int completedLessonCount,
            int totalPublishedLessonCount,
            BigDecimal moduleCompletionPercent,
            Instant lastActivityAt) {
        this.user = user;
        this.moduleType = moduleType;
        this.learnedVocabularyCount = learnedVocabularyCount;
        this.completedLessonCount = completedLessonCount;
        this.totalPublishedLessonCount = totalPublishedLessonCount;
        this.moduleCompletionPercent = moduleCompletionPercent;
        this.lastActivityAt = lastActivityAt;
    }

    public ModuleType getModuleType() {
        return moduleType;
    }

    public int getLearnedVocabularyCount() {
        return learnedVocabularyCount;
    }

    public int getCompletedLessonCount() {
        return completedLessonCount;
    }

    public BigDecimal getModuleCompletionPercent() {
        return moduleCompletionPercent;
    }

    public Instant getLastActivityAt() {
        return lastActivityAt;
    }
}
