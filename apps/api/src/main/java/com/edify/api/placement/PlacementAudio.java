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
@Table(name = "placement_audios")
public class PlacementAudio {
    @Id
    @Column(length = 50)
    private String id;

    @Enumerated(EnumType.STRING)
    @Column(name = "cefr_level", nullable = false, length = 5)
    private LearnerLevel cefrLevel;

    @Column(nullable = false)
    private String title;

    @Column(name = "audio_url", nullable = false, columnDefinition = "text")
    private String audioUrl;

    @Column(nullable = false, columnDefinition = "text")
    private String transcript;

    private String source;
    private String credit;

    @Column(name = "duration_sec", nullable = false)
    private int durationSec;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    protected PlacementAudio() {
    }

    public PlacementAudio(
            String id, LearnerLevel cefrLevel, String title, String audioUrl, String transcript,
            String source, String credit, int durationSec) {
        this.id = id;
        this.cefrLevel = cefrLevel;
        this.title = title;
        this.audioUrl = audioUrl;
        this.transcript = transcript;
        this.source = source;
        this.credit = credit;
        this.durationSec = durationSec;
    }

    public void update(
            LearnerLevel cefrLevel, String title, String audioUrl, String transcript,
            String source, String credit, int durationSec) {
        this.cefrLevel = cefrLevel;
        this.title = title;
        this.audioUrl = audioUrl;
        this.transcript = transcript;
        this.source = source;
        this.credit = credit;
        this.durationSec = durationSec;
    }

    public String getId() { return id; }
    public LearnerLevel getCefrLevel() { return cefrLevel; }
    public String getTitle() { return title; }
    public String getAudioUrl() { return audioUrl; }
    public String getTranscript() { return transcript; }
    public String getSource() { return source; }
    public String getCredit() { return credit; }
    public int getDurationSec() { return durationSec; }
}
