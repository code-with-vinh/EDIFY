package com.edify.api.vocabulary;

import java.time.Instant;

import com.edify.api.common.PublishStatus;
import com.edify.api.common.AccessLabel;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "vocabulary_terms")
public class VocabularyItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "lesson_title", nullable = false, length = 180)
    private String lessonTitle = "Vocabulary Lesson";

    @Column(nullable = false, length = 120)
    private String word;

    @Column(name = "meaning_vi", columnDefinition = "text")
    private String meaning;

    @Column(name = "phonetic")
    private String pronunciationText;

    @Column(name = "example_sentence", columnDefinition = "text")
    private String exampleSentence;

    @Column(name = "example_meaning_vi", columnDefinition = "text")
    private String exampleSentenceMeaning;

    private String level;

    private String topic;

    @Column(name = "part_of_speech")
    private String partOfSpeech;

    @Column(name = "sort_order", nullable = false)
    private int sortOrder;

    @Enumerated(EnumType.STRING)
    @Column(name = "publish_status", nullable = false, length = 30)
    private PublishStatus publishStatus = PublishStatus.DRAFT;

    @Enumerated(EnumType.STRING)
    @Column(name = "access_label", nullable = false, length = 30)
    private AccessLabel accessLabel = AccessLabel.FREE;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    protected VocabularyItem() {
    }

    public VocabularyItem(
            String lessonTitle,
            String word,
            String meaning,
            String pronunciationText,
            String exampleSentence,
            String exampleSentenceMeaning,
            String level,
            String topic,
            PublishStatus publishStatus) {
        this.lessonTitle = lessonTitle;
        this.word = word;
        this.meaning = meaning;
        this.pronunciationText = pronunciationText;
        this.exampleSentence = exampleSentence;
        this.exampleSentenceMeaning = exampleSentenceMeaning;
        this.level = level;
        this.topic = topic;
        this.publishStatus = publishStatus;
    }

    public Long getId() {
        return id;
    }

    public String getLessonTitle() {
        return lessonTitle;
    }

    public String getWord() {
        return word;
    }

    public String getMeaning() {
        return meaning;
    }

    public String getPronunciationText() {
        return pronunciationText;
    }

    public String getExampleSentence() {
        return exampleSentence;
    }

    public String getExampleSentenceMeaning() {
        return exampleSentenceMeaning;
    }

    public String getLevel() {
        return level;
    }

    public String getTopic() {
        return topic;
    }

    public String getPartOfSpeech() {
        return partOfSpeech;
    }

    public PublishStatus getPublishStatus() {
        return publishStatus;
    }

    public AccessLabel getAccessLabel() {
        return accessLabel;
    }

    public void updateDraft(
            String lessonTitle,
            String word,
            String meaning,
            String pronunciationText,
            String exampleSentence,
            String exampleSentenceMeaning,
            String level,
            String topic) {
        this.lessonTitle = lessonTitle;
        this.word = word;
        this.meaning = meaning;
        this.pronunciationText = pronunciationText;
        this.exampleSentence = exampleSentence;
        this.exampleSentenceMeaning = exampleSentenceMeaning;
        this.level = level;
        this.topic = topic;
        this.updatedAt = Instant.now();
    }

    public void updateAccessLabel(AccessLabel accessLabel) {
        this.accessLabel = accessLabel == null ? AccessLabel.FREE : accessLabel;
        this.updatedAt = Instant.now();
    }

    public void updateStatus(PublishStatus publishStatus) {
        this.publishStatus = publishStatus;
        this.updatedAt = Instant.now();
    }
}
