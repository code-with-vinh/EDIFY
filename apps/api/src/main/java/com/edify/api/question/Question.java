package com.edify.api.question;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import com.edify.api.common.Skill;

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
@Table(name = "questions")
public class Question {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(name = "owner_type", nullable = false, length = 40)
    private QuestionOwnerType ownerType;

    @Column(name = "owner_id", nullable = false)
    private Long ownerId;

    @Column(nullable = false, columnDefinition = "text")
    private String prompt;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private Skill skill = Skill.GENERAL;

    @Column(length = 100)
    private String topic;

    @Column(name = "sort_order", nullable = false)
    private int sortOrder;

    @Column(columnDefinition = "text")
    private String explanation;

    @Column(nullable = false)
    private boolean active = true;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    @OneToMany(mappedBy = "question", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @OrderBy("sortOrder asc, id asc")
    private List<AnswerOption> options = new ArrayList<>();

    protected Question() {
    }

    public Question(
            QuestionOwnerType ownerType,
            Long ownerId,
            String prompt,
            Skill skill,
            String topic,
            int sortOrder,
            String explanation) {
        this.ownerType = ownerType;
        this.ownerId = ownerId;
        this.prompt = prompt;
        this.skill = skill;
        this.topic = topic;
        this.sortOrder = sortOrder;
        this.explanation = explanation;
    }

    public Long getId() {
        return id;
    }

    public QuestionOwnerType getOwnerType() {
        return ownerType;
    }

    public Long getOwnerId() {
        return ownerId;
    }

    public String getPrompt() {
        return prompt;
    }

    public String getExplanation() {
        return explanation;
    }

    public List<AnswerOption> getOptions() {
        return options;
    }

    public void addOption(AnswerOption option) {
        options.add(option);
        option.setQuestion(this);
    }
}
