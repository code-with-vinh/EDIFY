package com.edify.api.grammar;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import com.edify.api.common.AccessLabel;
import com.edify.api.common.PublishStatus;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "grammar_lessons")
public class GrammarLesson {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 180)
    private String title;

    @Column(nullable = false, length = 40)
    private String level;

    @Column(nullable = false, length = 100)
    private String topic;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "explanation_blocks", nullable = false, columnDefinition = "jsonb")
    private List<String> explanationBlocks = new ArrayList<>();

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(nullable = false, columnDefinition = "jsonb")
    private List<String> examples = new ArrayList<>();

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

    protected GrammarLesson() {
    }

    public GrammarLesson(
            String title,
            String level,
            String topic,
            List<String> explanationBlocks,
            List<String> examples,
            PublishStatus publishStatus) {
        this.title = title;
        this.level = level;
        this.topic = topic;
        this.explanationBlocks = explanationBlocks;
        this.examples = examples;
        this.publishStatus = publishStatus;
    }

    public Long getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public String getLevel() {
        return level;
    }

    public String getTopic() {
        return topic;
    }

    public List<String> getExplanationBlocks() {
        return explanationBlocks;
    }

    public List<String> getExamples() {
        return examples;
    }

    public PublishStatus getPublishStatus() {
        return publishStatus;
    }

    public AccessLabel getAccessLabel() {
        return accessLabel;
    }

    public void updateDraft(String title, String level, String topic, List<String> explanationBlocks, List<String> examples) {
        this.title = title;
        this.level = level;
        this.topic = topic;
        this.explanationBlocks = explanationBlocks;
        this.examples = examples;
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
