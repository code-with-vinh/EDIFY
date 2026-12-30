package com.edify.api.vocabulary;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import com.edify.api.user.User;

import jakarta.persistence.CascadeType;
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
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;

@Entity
@Table(name = "vocabulary_learning_sessions")
public class VocabularyLearningSession {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    private String topic;

    private String level;

    @Column(name = "requested_word_count", nullable = false)
    private int requestedWordCount;

    @Column(name = "actual_word_count", nullable = false)
    private int actualWordCount;

    @Column(name = "review_mode", nullable = false)
    private boolean reviewMode;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private VocabularyLearningSessionStatus status = VocabularyLearningSessionStatus.IN_PROGRESS;

    @Column(name = "started_at", nullable = false)
    private Instant startedAt = Instant.now();

    @Column(name = "completed_at")
    private Instant completedAt;

    @Column(name = "cancelled_at")
    private Instant cancelledAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    @OneToMany(mappedBy = "session", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<VocabularyLearningSessionItem> items = new ArrayList<>();

    protected VocabularyLearningSession() {
    }

    public VocabularyLearningSession(User user, String topic, String level, int requestedWordCount, int actualWordCount, boolean reviewMode) {
        this.user = user;
        this.topic = blankToNull(topic);
        this.level = blankToNull(level);
        this.requestedWordCount = requestedWordCount;
        this.actualWordCount = actualWordCount;
        this.reviewMode = reviewMode;
    }

    public void addItem(VocabularyItem vocabularyItem, int itemOrder) {
        VocabularyLearningSessionItem item = new VocabularyLearningSessionItem(this, vocabularyItem, itemOrder);
        items.add(item);
    }

    public void complete() {
        this.status = VocabularyLearningSessionStatus.COMPLETED;
        this.completedAt = Instant.now();
        this.updatedAt = this.completedAt;
    }

    public void cancel() {
        this.status = VocabularyLearningSessionStatus.CANCELLED;
        this.cancelledAt = Instant.now();
        this.updatedAt = this.cancelledAt;
    }

    public Long getId() { return id; }
    public User getUser() { return user; }
    public String getTopic() { return topic; }
    public String getLevel() { return level; }
    public int getRequestedWordCount() { return requestedWordCount; }
    public int getActualWordCount() { return actualWordCount; }
    public boolean isReviewMode() { return reviewMode; }
    public VocabularyLearningSessionStatus getStatus() { return status; }
    public Instant getStartedAt() { return startedAt; }
    public Instant getCompletedAt() { return completedAt; }
    public List<VocabularyLearningSessionItem> getItems() { return items; }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
