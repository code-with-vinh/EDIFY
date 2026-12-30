package com.edify.api.vocabulary;

import java.time.Instant;

import com.edify.api.user.User;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

@Entity
@Table(
        name = "vocabulary_progress",
        uniqueConstraints = @UniqueConstraint(
                name = "uq_vocabulary_progress_user_item",
                columnNames = {"user_id", "vocabulary_item_id"})
)
public class VocabularyProgress {

    @Id
    @GeneratedValue
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "vocabulary_item_id", nullable = false)
    private VocabularyItem vocabularyItem;

    @Column(name = "learned_at", nullable = false)
    private Instant learnedAt = Instant.now();

    protected VocabularyProgress() {
    }

    public VocabularyProgress(User user, VocabularyItem vocabularyItem) {
        this.user = user;
        this.vocabularyItem = vocabularyItem;
    }

    public Long getVocabularyItemId() {
        return vocabularyItem.getId();
    }
}
