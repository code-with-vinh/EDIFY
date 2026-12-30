package com.edify.api.placement;

import java.math.BigDecimal;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;

import com.edify.api.personalization.LearnerLevel;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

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
import jakarta.persistence.UniqueConstraint;

@Entity
@Table(name = "placement_skill_states", uniqueConstraints = @UniqueConstraint(columnNames = {"session_id", "skill"}))
public class PlacementSkillState {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "session_id", nullable = false)
    private PlacementSession session;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private PlacementSkill skill;

    @Enumerated(EnumType.STRING)
    @Column(name = "current_level", nullable = false, length = 5)
    private LearnerLevel currentLevel;

    @Column(name = "correct_streak", nullable = false)
    private int correctStreak;

    @Column(name = "wrong_streak", nullable = false)
    private int wrongStreak;

    @Column(name = "question_count", nullable = false)
    private int questionCount;

    @Column(name = "fast_answer_count", nullable = false)
    private int fastAnswerCount;

    @Column(name = "score_by_level_json", nullable = false, columnDefinition = "jsonb")
    @JdbcTypeCode(SqlTypes.JSON)
    private Map<LearnerLevel, PlacementLevelScore> scoreByLevel = new HashMap<>();

    @Enumerated(EnumType.STRING)
    @Column(name = "final_level", length = 5)
    private LearnerLevel finalLevel;

    @Column(precision = 5, scale = 4)
    private BigDecimal confidence;

    @Column(nullable = false)
    private boolean completed;

    protected PlacementSkillState() {
    }

    public PlacementSkillState(PlacementSession session, PlacementSkill skill, LearnerLevel currentLevel) {
        this.session = session;
        this.skill = skill;
        this.currentLevel = currentLevel;
    }

    public void record(boolean correct, boolean fast, LearnerLevel testedLevel, LearnerLevel nextLevel, int nextCorrectStreak, int nextWrongStreak) {
        Map<LearnerLevel, PlacementLevelScore> scores = scores();
        PlacementLevelScore old = scores.getOrDefault(testedLevel, new PlacementLevelScore(0, 0));
        scores.put(testedLevel, new PlacementLevelScore(old.correct() + (correct ? 1 : 0), old.total() + 1));
        this.scoreByLevel = new HashMap<>(scores);
        this.questionCount++;
        if (fast) this.fastAnswerCount++;
        this.currentLevel = nextLevel;
        this.correctStreak = nextCorrectStreak;
        this.wrongStreak = nextWrongStreak;
    }

    public void finish(LearnerLevel finalLevel, double confidence) {
        this.finalLevel = finalLevel;
        this.confidence = BigDecimal.valueOf(confidence).setScale(4, java.math.RoundingMode.HALF_UP);
        this.completed = true;
        this.correctStreak = 0;
        this.wrongStreak = 0;
    }

    public Map<LearnerLevel, PlacementLevelScore> scores() {
        EnumMap<LearnerLevel, PlacementLevelScore> scores = new EnumMap<>(LearnerLevel.class);
        if (scoreByLevel != null) scores.putAll(scoreByLevel);
        return scores;
    }

    public PlacementSession getSession() { return session; }
    public PlacementSkill getSkill() { return skill; }
    public LearnerLevel getCurrentLevel() { return currentLevel; }
    public int getCorrectStreak() { return correctStreak; }
    public int getWrongStreak() { return wrongStreak; }
    public int getQuestionCount() { return questionCount; }
    public int getFastAnswerCount() { return fastAnswerCount; }
    public LearnerLevel getFinalLevel() { return finalLevel; }
    public BigDecimal getConfidence() { return confidence; }
    public boolean isCompleted() { return completed; }
}
