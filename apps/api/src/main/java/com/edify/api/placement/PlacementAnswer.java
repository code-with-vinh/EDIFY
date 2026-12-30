package com.edify.api.placement;

import java.time.Instant;
import java.util.UUID;

import com.edify.api.personalization.LearnerLevel;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

@Entity
@Table(name = "placement_answers", uniqueConstraints = @UniqueConstraint(columnNames = {"session_id", "question_id"}))
public class PlacementAnswer {
    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "session_id", nullable = false)
    private PlacementSession session;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "question_id", nullable = false)
    private PlacementQuestion question;

    @Enumerated(EnumType.STRING)
    @Column(name = "tested_level", nullable = false, length = 5)
    private LearnerLevel testedLevel;

    @Column(name = "selected_answer", nullable = false, columnDefinition = "text")
    private String selectedAnswer;

    @Column(name = "is_correct", nullable = false)
    private boolean correct;

    @Column(name = "time_spent_ms", nullable = false)
    private int timeSpentMs;

    @Column(name = "suspicious_fast", nullable = false)
    private boolean suspiciousFast;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected PlacementAnswer() {
    }

    public PlacementAnswer(PlacementSession session, PlacementQuestion question, String selectedAnswer, boolean correct, int timeSpentMs, boolean suspiciousFast) {
        this.id = UUID.randomUUID();
        this.session = session;
        this.question = question;
        this.testedLevel = question.getCefrLevel();
        this.selectedAnswer = selectedAnswer;
        this.correct = correct;
        this.timeSpentMs = timeSpentMs;
        this.suspiciousFast = suspiciousFast;
        this.createdAt = Instant.now();
    }

    public PlacementQuestion getQuestion() { return question; }
    public String getSelectedAnswer() { return selectedAnswer; }
    public boolean isCorrect() { return correct; }
    public int getTimeSpentMs() { return timeSpentMs; }
    public boolean isSuspiciousFast() { return suspiciousFast; }
}
