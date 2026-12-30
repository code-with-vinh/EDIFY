package com.edify.api.placement;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import com.edify.api.personalization.LearnerLevel;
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
@Table(name = "placement_questions")
public class PlacementQuestion {
    @Id
    @Column(length = 50)
    private String id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private PlacementSkill skill;

    @Enumerated(EnumType.STRING)
    @Column(name = "cefr_level", nullable = false, length = 5)
    private LearnerLevel cefrLevel;

    @Enumerated(EnumType.STRING)
    @Column(name = "question_type", nullable = false, length = 30)
    private PlacementQuestionType questionType;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "passage_id")
    private PlacementPassage passage;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "audio_id")
    private PlacementAudio audio;

    @Column(name = "question_text", nullable = false, columnDefinition = "text")
    private String questionText;

    @Column(name = "options_json", nullable = false, columnDefinition = "jsonb")
    @JdbcTypeCode(SqlTypes.JSON)
    private List<String> options = new ArrayList<>();

    @Column(name = "answer_text", nullable = false, columnDefinition = "text")
    private String answerText;

    @Column(nullable = false, columnDefinition = "text")
    private String explanation;

    @Column(nullable = false, columnDefinition = "smallint")
    private short difficulty;

    @Column(name = "tags_json", nullable = false, columnDefinition = "jsonb")
    @JdbcTypeCode(SqlTypes.JSON)
    private List<String> tags = new ArrayList<>();

    @Column(name = "estimated_time_sec", nullable = false)
    private int estimatedTimeSec;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private PlacementContentStatus status = PlacementContentStatus.DRAFT;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    protected PlacementQuestion() {
    }

    public PlacementQuestion(
            String id,
            PlacementSkill skill,
            LearnerLevel cefrLevel,
            PlacementQuestionType questionType,
            String questionText,
            List<String> options,
            String answerText,
            String explanation,
            int difficulty,
            List<String> tags,
            int estimatedTimeSec) {
        this.id = id;
        this.skill = skill;
        this.cefrLevel = cefrLevel;
        this.questionType = questionType;
        this.questionText = questionText;
        this.answerText = answerText;
        this.explanation = explanation;
        this.difficulty = (short) difficulty;
        this.estimatedTimeSec = estimatedTimeSec;
        this.options = new ArrayList<>(options);
        this.tags = new ArrayList<>(tags == null ? List.of() : tags);
    }

    public void update(
            PlacementSkill skill,
            LearnerLevel cefrLevel,
            PlacementQuestionType questionType,
            String questionText,
            List<String> options,
            String answerText,
            String explanation,
            int difficulty,
            List<String> tags,
            int estimatedTimeSec,
            PlacementPassage passage,
            PlacementAudio audio) {
        if (status != PlacementContentStatus.DRAFT) {
            throw new IllegalArgumentException("Only draft placement questions can be updated");
        }
        this.skill = skill;
        this.cefrLevel = cefrLevel;
        this.questionType = questionType;
        this.questionText = questionText;
        this.answerText = answerText;
        this.explanation = explanation;
        this.difficulty = (short) difficulty;
        this.estimatedTimeSec = estimatedTimeSec;
        this.passage = passage;
        this.audio = audio;
        this.options = new ArrayList<>(options);
        this.tags = new ArrayList<>(tags == null ? List.of() : tags);
        this.updatedAt = Instant.now();
    }

    public void activate() { this.status = PlacementContentStatus.ACTIVE; this.updatedAt = Instant.now(); }
    public void archive() { this.status = PlacementContentStatus.ARCHIVED; this.updatedAt = Instant.now(); }

    public List<String> options() { return List.copyOf(options); }
    public List<String> tags() { return List.copyOf(tags); }

    public String getId() { return id; }
    public PlacementSkill getSkill() { return skill; }
    public LearnerLevel getCefrLevel() { return cefrLevel; }
    public PlacementQuestionType getQuestionType() { return questionType; }
    public PlacementPassage getPassage() { return passage; }
    public PlacementAudio getAudio() { return audio; }
    public String getQuestionText() { return questionText; }
    public String getAnswerText() { return answerText; }
    public String getExplanation() { return explanation; }
    public int getDifficulty() { return difficulty; }
    public int getEstimatedTimeSec() { return estimatedTimeSec; }
    public PlacementContentStatus getStatus() { return status; }
}
