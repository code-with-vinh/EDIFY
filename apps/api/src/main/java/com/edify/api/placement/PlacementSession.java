package com.edify.api.placement;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import com.edify.api.personalization.LearnerLevel;
import com.edify.api.user.User;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "placement_sessions")
public class PlacementSession {
    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private PlacementSessionStatus status;

    @Enumerated(EnumType.STRING)
    @Column(name = "current_skill", length = 30)
    private PlacementSkill currentSkill;

    @Column(name = "rule_version", nullable = false, length = 30)
    private String ruleVersion;

    @Enumerated(EnumType.STRING)
    @Column(name = "self_estimated_level", length = 5)
    private LearnerLevel selfEstimatedLevel;

    @Enumerated(EnumType.STRING)
    @Column(name = "overall_level", length = 5)
    private LearnerLevel overallLevel;

    @Column(precision = 5, scale = 4)
    private BigDecimal confidence;

    @Column(name = "weak_skills_json", columnDefinition = "jsonb")
    @JdbcTypeCode(SqlTypes.JSON)
    private List<PlacementSkill> weakSkills;

    @Column(name = "recommended_path", length = 80)
    private String recommendedPath;

    @Column(name = "next_game_area", length = 80)
    private String nextGameArea;

    @Column(name = "started_at", nullable = false)
    private Instant startedAt;

    @Column(name = "finished_at")
    private Instant finishedAt;

    protected PlacementSession() {
    }

    public PlacementSession(User user, LearnerLevel selfEstimatedLevel, String ruleVersion) {
        this.id = UUID.randomUUID();
        this.user = user;
        this.selfEstimatedLevel = selfEstimatedLevel;
        this.ruleVersion = ruleVersion;
        this.status = PlacementSessionStatus.IN_PROGRESS;
        this.currentSkill = PlacementSkill.VOCABULARY;
        this.startedAt = Instant.now();
    }

    public void moveTo(PlacementSkill skill) { this.currentSkill = skill; }

    public void complete(
            LearnerLevel overallLevel,
            double confidence,
            List<PlacementSkill> weakSkills,
            String recommendedPath,
            String nextGameArea) {
        this.status = PlacementSessionStatus.COMPLETED;
        this.currentSkill = null;
        this.overallLevel = overallLevel;
        this.confidence = BigDecimal.valueOf(confidence).setScale(4, java.math.RoundingMode.HALF_UP);
        this.weakSkills = List.copyOf(weakSkills);
        this.recommendedPath = recommendedPath;
        this.nextGameArea = nextGameArea;
        this.finishedAt = Instant.now();
    }

    public List<PlacementSkill> weakSkills() {
        return weakSkills == null ? List.of() : List.copyOf(weakSkills);
    }

    public UUID getId() { return id; }
    public User getUser() { return user; }
    public PlacementSessionStatus getStatus() { return status; }
    public PlacementSkill getCurrentSkill() { return currentSkill; }
    public String getRuleVersion() { return ruleVersion; }
    public LearnerLevel getSelfEstimatedLevel() { return selfEstimatedLevel; }
    public LearnerLevel getOverallLevel() { return overallLevel; }
    public BigDecimal getConfidence() { return confidence; }
    public String getRecommendedPath() { return recommendedPath; }
    public String getNextGameArea() { return nextGameArea; }
    public Instant getStartedAt() { return startedAt; }
    public Instant getFinishedAt() { return finishedAt; }
}
