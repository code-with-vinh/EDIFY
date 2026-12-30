package com.edify.api.vocabulary;

import java.time.Instant;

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
@Table(name = "vocabulary_learning_session_items")
public class VocabularyLearningSessionItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "session_id", nullable = false)
    private VocabularyLearningSession session;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "vocabulary_item_id", nullable = false)
    private VocabularyItem vocabularyItem;

    @Column(name = "item_order", nullable = false)
    private int itemOrder;

    @Column(nullable = false)
    private boolean flipped;

    @Enumerated(EnumType.STRING)
    @Column(length = 30)
    private FlashcardResponse response;

    @Column(name = "answered_at")
    private Instant answeredAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    protected VocabularyLearningSessionItem() {
    }

    public VocabularyLearningSessionItem(VocabularyLearningSession session, VocabularyItem vocabularyItem, int itemOrder) {
        this.session = session;
        this.vocabularyItem = vocabularyItem;
        this.itemOrder = itemOrder;
    }

    public void markFlipped() {
        this.flipped = true;
        this.updatedAt = Instant.now();
    }

    public void recordResponse(FlashcardResponse response) {
        this.flipped = true;
        this.response = response;
        this.answeredAt = Instant.now();
        this.updatedAt = this.answeredAt;
    }

    public Long getId() { return id; }
    public VocabularyLearningSession getSession() { return session; }
    public VocabularyItem getVocabularyItem() { return vocabularyItem; }
    public int getItemOrder() { return itemOrder; }
    public boolean isFlipped() { return flipped; }
    public FlashcardResponse getResponse() { return response; }
    public Instant getAnsweredAt() { return answeredAt; }
}
