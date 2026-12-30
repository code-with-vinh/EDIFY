package com.edify.api.vocabulary;

import java.time.Instant;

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

@Entity
@Table(name = "vocabulary_quiz_questions")
public class VocabularyQuizQuestion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "session_id", nullable = false)
    private VocabularyQuizSession session;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "vocabulary_id", nullable = false)
    private VocabularyItem vocabularyItem;

    @Enumerated(EnumType.STRING)
    @Column(name = "question_type", nullable = false, length = 30)
    private VocabularyQuizQuestionType questionType;

    @Column(name = "question_text", nullable = false, columnDefinition = "text")
    private String questionText;

    @Column(name = "correct_answer", nullable = false, columnDefinition = "text")
    private String correctAnswer;

    @Column(name = "options_json", nullable = false, columnDefinition = "text")
    private String optionsJson;

    @Column(name = "selected_answer", length = 80)
    private String selectedAnswer;

    @Column(name = "is_correct")
    private Boolean correct;

    @Column(name = "answered_at")
    private Instant answeredAt;

    @Column(name = "order_index", nullable = false)
    private int orderIndex;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    protected VocabularyQuizQuestion() {
    }

    public VocabularyQuizQuestion(
            VocabularyItem vocabularyItem,
            VocabularyQuizQuestionType questionType,
            String questionText,
            String correctAnswer,
            String optionsJson,
            int orderIndex) {
        this.vocabularyItem = vocabularyItem;
        this.questionType = questionType;
        this.questionText = questionText;
        this.correctAnswer = correctAnswer;
        this.optionsJson = optionsJson;
        this.orderIndex = orderIndex;
    }

    void assignSession(VocabularyQuizSession session) {
        this.session = session;
    }

    public void saveAnswer(String selectedAnswer) {
        this.selectedAnswer = selectedAnswer;
        this.answeredAt = Instant.now();
        this.updatedAt = answeredAt;
    }

    public void grade(boolean correct) {
        this.correct = correct;
        this.updatedAt = Instant.now();
    }

    public Long getId() { return id; }
    public VocabularyQuizSession getSession() { return session; }
    public VocabularyItem getVocabularyItem() { return vocabularyItem; }
    public VocabularyQuizQuestionType getQuestionType() { return questionType; }
    public String getQuestionText() { return questionText; }
    public String getCorrectAnswer() { return correctAnswer; }
    public String getOptionsJson() { return optionsJson; }
    public String getSelectedAnswer() { return selectedAnswer; }
    public Boolean isCorrect() { return correct; }
    public Instant getAnsweredAt() { return answeredAt; }
    public int getOrderIndex() { return orderIndex; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
