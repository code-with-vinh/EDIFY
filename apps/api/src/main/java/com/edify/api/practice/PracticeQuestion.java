package com.edify.api.practice;

import java.util.ArrayList;
import java.util.List;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;

@Entity
@Table(name = "practice_questions")
public class PracticeQuestion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private PracticeSkill skill;

    @Column(nullable = false)
    private String title;

    @Column(nullable = false, columnDefinition = "text")
    private String prompt;

    @Column(columnDefinition = "text")
    private String passage;

    @Column(name = "audio_url")
    private String audioUrl;

    private String difficulty;

    @Column(columnDefinition = "text")
    private String explanation;

    @Column(name = "correct_option_key", nullable = false, length = 4)
    private String correctOptionKey;

    @OneToMany(mappedBy = "question", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @OrderBy("optionKey asc")
    private List<PracticeOption> options = new ArrayList<>();

    protected PracticeQuestion() {
    }

    public Long getId() {
        return id;
    }

    public PracticeSkill getSkill() {
        return skill;
    }

    public String getTitle() {
        return title;
    }

    public String getPrompt() {
        return prompt;
    }

    public String getPassage() {
        return passage;
    }

    public String getAudioUrl() {
        return audioUrl;
    }

    public String getDifficulty() {
        return difficulty;
    }

    public String getExplanation() {
        return explanation;
    }

    public String getCorrectOptionKey() {
        return correctOptionKey;
    }

    public List<PracticeOption> getOptions() {
        return options;
    }
}
