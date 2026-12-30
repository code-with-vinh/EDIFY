package com.edify.api.personalization;

import java.time.Instant;
import java.time.LocalDate;

import com.edify.api.user.User;
import com.edify.api.vocabulary.VocabularyItem;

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
@Table(name = "vocabulary_review_items")
public class VocabularyReviewItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "vocabulary_item_id", nullable = false)
    private VocabularyItem vocabularyItem;

    @Column(name = "due_date", nullable = false)
    private LocalDate dueDate;

    @Enumerated(EnumType.STRING)
    @Column(name = "last_review_result", length = 30)
    private ReviewResult lastReviewResult;

    @Column(name = "next_review_interval_days")
    private Integer nextReviewIntervalDays;

    @Column(name = "review_count", nullable = false)
    private int reviewCount;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    @Column(name = "last_reviewed_at")
    private Instant lastReviewedAt;

    protected VocabularyReviewItem() {
    }

    public VocabularyReviewItem(User user, VocabularyItem vocabularyItem, LocalDate dueDate) {
        this.user = user;
        this.vocabularyItem = vocabularyItem;
        this.dueDate = dueDate;
        this.nextReviewIntervalDays = 1;
    }

    public void record(ReviewResult result, LocalDate today) {
        int interval = result == ReviewResult.REMEMBERED ? Math.max(3, (nextReviewIntervalDays == null ? 1 : nextReviewIntervalDays) * 2) : 1;
        this.lastReviewResult = result;
        this.nextReviewIntervalDays = interval;
        this.dueDate = today.plusDays(interval);
        this.reviewCount += 1;
        this.lastReviewedAt = Instant.now();
        this.updatedAt = this.lastReviewedAt;
    }

    public Long getId() { return id; }
    public VocabularyItem getVocabularyItem() { return vocabularyItem; }
    public LocalDate getDueDate() { return dueDate; }
    public ReviewResult getLastReviewResult() { return lastReviewResult; }
    public Integer getNextReviewIntervalDays() { return nextReviewIntervalDays; }
    public int getReviewCount() { return reviewCount; }
}
