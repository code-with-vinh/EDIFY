package com.edify.api.placement;

import java.time.Instant;

import com.edify.api.personalization.LearnerLevel;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "placement_passages")
public class PlacementPassage {
    @Id
    @Column(length = 50)
    private String id;

    @Enumerated(EnumType.STRING)
    @Column(name = "cefr_level", nullable = false, length = 5)
    private LearnerLevel cefrLevel;

    @Column(nullable = false)
    private String title;

    @Column(nullable = false, columnDefinition = "text")
    private String content;

    private String source;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    protected PlacementPassage() {
    }

    public PlacementPassage(String id, LearnerLevel cefrLevel, String title, String content, String source) {
        this.id = id;
        this.cefrLevel = cefrLevel;
        this.title = title;
        this.content = content;
        this.source = source;
    }

    public void update(LearnerLevel cefrLevel, String title, String content, String source) {
        this.cefrLevel = cefrLevel;
        this.title = title;
        this.content = content;
        this.source = source;
    }

    public String getId() { return id; }
    public LearnerLevel getCefrLevel() { return cefrLevel; }
    public String getTitle() { return title; }
    public String getContent() { return content; }
    public String getSource() { return source; }
}
