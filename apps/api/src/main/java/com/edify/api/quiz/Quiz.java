package com.edify.api.quiz;

import java.time.Instant;

import com.edify.api.common.AccessLabel;
import com.edify.api.common.PublishStatus;
import com.edify.api.common.Skill;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "quizzes")
public class Quiz {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 180)
    private String title;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private Skill skill = Skill.GENERAL;

    @Column(length = 100)
    private String topic;

    @Column(length = 40)
    private String level;

    @Column(columnDefinition = "text")
    private String description;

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

    protected Quiz() {
    }

    public Quiz(
            String title,
            Skill skill,
            String topic,
            String level,
            String description,
            PublishStatus publishStatus) {
        this.title = title;
        this.skill = skill;
        this.topic = topic;
        this.level = level;
        this.description = description;
        this.publishStatus = publishStatus;
    }

    public Long getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public Skill getSkill() {
        return skill;
    }

    public String getTopic() {
        return topic;
    }

    public String getLevel() {
        return level;
    }

    public String getDescription() {
        return description;
    }

    public PublishStatus getPublishStatus() {
        return publishStatus;
    }

    public AccessLabel getAccessLabel() {
        return accessLabel;
    }

    public void updateDraft(String title, Skill skill, String topic, String level, String description) {
        this.title = title;
        this.skill = skill;
        this.topic = topic;
        this.level = level;
        this.description = description;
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
