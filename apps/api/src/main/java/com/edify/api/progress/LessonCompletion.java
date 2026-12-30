package com.edify.api.progress;

import java.time.Instant;

import com.edify.api.common.ModuleType;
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
import jakarta.persistence.UniqueConstraint;

@Entity
@Table(
        name = "lesson_completions",
        uniqueConstraints = @UniqueConstraint(
                name = "uq_lesson_completion",
                columnNames = {"user_id", "module_type", "lesson_id"})
)
public class LessonCompletion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Enumerated(EnumType.STRING)
    @Column(name = "module_type", nullable = false, length = 30)
    private ModuleType moduleType;

    @Column(name = "lesson_id", nullable = false)
    private Long lessonId;

    @Column(name = "completed_at", nullable = false)
    private Instant completedAt = Instant.now();

    protected LessonCompletion() {
    }

    public LessonCompletion(User user, ModuleType moduleType, Long lessonId) {
        this.user = user;
        this.moduleType = moduleType;
        this.lessonId = lessonId;
    }

    public Long getLessonId() {
        return lessonId;
    }

    public Instant getCompletedAt() {
        return completedAt;
    }
}
