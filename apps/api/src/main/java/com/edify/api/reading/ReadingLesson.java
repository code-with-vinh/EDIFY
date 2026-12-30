package com.edify.api.reading;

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
@Table(name = "reading_lessons")
public class ReadingLesson {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 180)
    private String title;

    @Column(nullable = false, length = 40)
    private String level;

    @Column(nullable = false, length = 100)
    private String topic;

    @Column(name = "passage_content", nullable = false, columnDefinition = "text")
    private String passageContent;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "content_blocks", nullable = false, columnDefinition = "jsonb")
    private List<String> contentBlocks = new ArrayList<>();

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

    protected ReadingLesson() {
    }

    public ReadingLesson(
            String title,
            String level,
            String topic,
            String passageContent,
            PublishStatus publishStatus) {
        this.title = title;
        this.level = level;
        this.topic = topic;
        this.passageContent = passageContent;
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

    public String getPassageContent() {
        return passageContent;
    }

    public PublishStatus getPublishStatus() {
        return publishStatus;
    }

    public AccessLabel getAccessLabel() {
        return accessLabel;
    }

    public void updateDraft(String title, String level, String topic, String passageContent) {
        this.title = title;
        this.level = level;
        this.topic = topic;
        this.passageContent = passageContent;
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
