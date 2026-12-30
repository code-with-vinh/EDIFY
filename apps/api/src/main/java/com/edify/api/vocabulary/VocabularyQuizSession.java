package com.edify.api.vocabulary;

import java.math.BigDecimal;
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
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;

@Entity
@Table(name = "vocabulary_quiz_sessions")
public class VocabularyQuizSession {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private VocabularyQuizDirection direction;

    @Column(name = "word_type", length = 60)
    private String wordType;

    @Column(length = 30)
    private String level;

    @Column(length = 120)
    private String topic;

    @Enumerated(EnumType.STRING)
    @Column(name = "word_source", nullable = false, length = 40)
    private VocabularyQuizWordSource wordSource;

    @Column(name = "requested_count", nullable = false)
    private int requestedCount;

    @Column(name = "actual_count", nullable = false)
    private int actualCount;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private VocabularyQuizSessionStatus status = VocabularyQuizSessionStatus.IN_PROGRESS;

    @Column(name = "score_percent")
    private BigDecimal scorePercent;

    @Column(name = "correct_count", nullable = false)
    private int correctCount;

    @Column(name = "wrong_count", nullable = false)
    private int wrongCount;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "original_session_id")
    private VocabularyQuizSession originalSession;

    @Column(name = "started_at", nullable = false)
    private Instant startedAt = Instant.now();

    @Column(name = "completed_at")
    private Instant completedAt;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    @OneToMany(mappedBy = "session", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("orderIndex ASC")
    private List<VocabularyQuizQuestion> questions = new ArrayList<>();

    protected VocabularyQuizSession() {
    }

    public VocabularyQuizSession(
            User user,
            VocabularyQuizDirection direction,
            String wordType,
            String level,
            String topic,
            VocabularyQuizWordSource wordSource,
            int requestedCount,
            int actualCount,
            VocabularyQuizSession originalSession) {
        this.user = user;
        this.direction = direction;
        this.wordType = wordType;
        this.level = level;
        this.topic = topic;
        this.wordSource = wordSource;
        this.requestedCount = requestedCount;
        this.actualCount = actualCount;
        this.originalSession = originalSession;
    }

    public void addQuestion(VocabularyQuizQuestion question) {
        question.assignSession(this);
        questions.add(question);
        updatedAt = Instant.now();
    }

    public void complete(BigDecimal scorePercent, int correctCount, int wrongCount) {
        this.status = VocabularyQuizSessionStatus.COMPLETED;
        this.scorePercent = scorePercent;
        this.correctCount = correctCount;
        this.wrongCount = wrongCount;
        this.completedAt = Instant.now();
        this.updatedAt = completedAt;
    }

    public void cancel() {
        this.status = VocabularyQuizSessionStatus.CANCELLED;
        this.updatedAt = Instant.now();
    }

    public void expire() {
        this.status = VocabularyQuizSessionStatus.EXPIRED;
        this.updatedAt = Instant.now();
    }

    public Long getId() { return id; }
    public User getUser() { return user; }
    public VocabularyQuizDirection getDirection() { return direction; }
    public String getWordType() { return wordType; }
    public String getLevel() { return level; }
    public String getTopic() { return topic; }
    public VocabularyQuizWordSource getWordSource() { return wordSource; }
    public int getRequestedCount() { return requestedCount; }
    public int getActualCount() { return actualCount; }
    public VocabularyQuizSessionStatus getStatus() { return status; }
    public BigDecimal getScorePercent() { return scorePercent; }
    public int getCorrectCount() { return correctCount; }
    public int getWrongCount() { return wrongCount; }
    public VocabularyQuizSession getOriginalSession() { return originalSession; }
    public Instant getStartedAt() { return startedAt; }
    public Instant getCompletedAt() { return completedAt; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public List<VocabularyQuizQuestion> getQuestions() { return questions; }
}
