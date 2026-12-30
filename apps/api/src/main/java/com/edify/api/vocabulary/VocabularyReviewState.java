package com.edify.api.vocabulary;

import java.time.Instant;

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
        name = "vocabulary_review_states",
        uniqueConstraints = @UniqueConstraint(
                name = "uq_vocabulary_review_states_user_item",
                columnNames = {"user_id", "vocabulary_item_id"})
)
public class VocabularyReviewState {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "vocabulary_item_id", nullable = false)
    private VocabularyItem vocabularyItem;

    @Column(name = "mastery_score", nullable = false)
    private int masteryScore;

    @Column(name = "known_count", nullable = false)
    private int knownCount;

    @Column(name = "unknown_count", nullable = false)
    private int unknownCount;

    @Column(name = "easy_count", nullable = false)
    private int easyCount;

    @Column(name = "hard_count", nullable = false)
    private int hardCount;

    @Enumerated(EnumType.STRING)
    @Column(name = "last_response", length = 30)
    private FlashcardResponse lastResponse;

    @Column(name = "last_reviewed_at")
    private Instant lastReviewedAt;

    @Column(name = "next_review_at")
    private Instant nextReviewAt;

    @Column(name = "review_due", nullable = false)
    private boolean reviewDue = true;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private VocabularyReviewStatus status = VocabularyReviewStatus.NEW;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    protected VocabularyReviewState() {
    }

    public VocabularyReviewState(User user, VocabularyItem vocabularyItem) {
        this.user = user;
        this.vocabularyItem = vocabularyItem;
    }

    public void record(FlashcardResponse response) {
        Instant now = Instant.now();
        this.lastResponse = response;
        this.lastReviewedAt = now;
        this.updatedAt = now;

        switch (response) {
            case KNOWN -> {
                knownCount += 1;
                masteryScore = clamp(masteryScore + 15);
                nextReviewAt = now.plusSeconds(7L * 24 * 60 * 60);
            }
            case ALREADY_KNOWN -> {
                knownCount += 1;
                masteryScore = clamp(masteryScore + 15);
                nextReviewAt = now.plusSeconds(7L * 24 * 60 * 60);
            }
            case EASY -> {
                easyCount += 1;
                masteryScore = clamp(masteryScore + 12);
                nextReviewAt = now.plusSeconds(5L * 24 * 60 * 60);
            }
            case UNKNOWN -> {
                unknownCount += 1;
                masteryScore = clamp(masteryScore - 15);
                nextReviewAt = now.plusSeconds(24L * 60 * 60);
            }
            case NOT_KNOWN -> {
                unknownCount += 1;
                masteryScore = clamp(masteryScore - 15);
                nextReviewAt = now.plusSeconds(24L * 60 * 60);
            }
            case HARD -> {
                hardCount += 1;
                masteryScore = clamp(masteryScore - 10);
                nextReviewAt = now.plusSeconds(24L * 60 * 60);
            }
        }

        this.reviewDue = nextReviewAt == null || !nextReviewAt.isAfter(now);
        this.status = resolveStatus();
    }

    public Long getId() { return id; }
    public VocabularyItem getVocabularyItem() { return vocabularyItem; }
    public int getMasteryScore() { return masteryScore; }
    public int getKnownCount() { return knownCount; }
    public int getUnknownCount() { return unknownCount; }
    public int getEasyCount() { return easyCount; }
    public int getHardCount() { return hardCount; }
    public Instant getNextReviewAt() { return nextReviewAt; }
    public boolean isReviewDue() { return reviewDue; }
    public VocabularyReviewStatus getStatus() { return status; }
    public FlashcardResponse getLastResponse() { return lastResponse; }

    public void recordQuizResult(boolean correct) {
        Instant now = Instant.now();
        this.lastReviewedAt = now;
        this.updatedAt = now;

        if (correct) {
            knownCount += 1;
            int recovery = status == VocabularyReviewStatus.HARD || (lastResponse != null && lastResponse.isUnknownLike())
                    ? 5
                    : 0;
            masteryScore = clamp(masteryScore + 10 + recovery);
            nextReviewAt = now.plusSeconds(5L * 24 * 60 * 60);
            lastResponse = FlashcardResponse.KNOWN;
        } else {
            unknownCount += 1;
            masteryScore = clamp(masteryScore - 5);
            nextReviewAt = now.plusSeconds(24L * 60 * 60);
            lastResponse = FlashcardResponse.UNKNOWN;
        }

        this.reviewDue = nextReviewAt == null || !nextReviewAt.isAfter(now);
        this.status = resolveStatus();
    }

    private VocabularyReviewStatus resolveStatus() {
        if (masteryScore >= 80) {
            return VocabularyReviewStatus.MASTERED;
        }
        if (hardCount > knownCount + easyCount || (lastResponse != null && lastResponse.isUnknownLike())) {
            return VocabularyReviewStatus.HARD;
        }
        if (masteryScore > 0) {
            return VocabularyReviewStatus.REVIEWING;
        }
        return VocabularyReviewStatus.LEARNING;
    }

    private int clamp(int value) {
        return Math.max(0, Math.min(100, value));
    }
}
