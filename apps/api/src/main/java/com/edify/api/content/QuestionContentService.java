package com.edify.api.content;

import java.util.List;

import org.springframework.stereotype.Service;

import com.edify.api.common.Skill;
import com.edify.api.content.dto.QuestionContentRequest;
import com.edify.api.question.AnswerOption;
import com.edify.api.question.Question;
import com.edify.api.question.QuestionOwnerType;
import com.edify.api.question.QuestionRepository;

@Service
public class QuestionContentService {

    private final QuestionRepository questionRepository;

    public QuestionContentService(QuestionRepository questionRepository) {
        this.questionRepository = questionRepository;
    }

    public void replaceQuestions(QuestionOwnerType ownerType, Long ownerId, List<QuestionContentRequest> requests) {
        var existingQuestions = questionRepository.findByOwnerTypeAndOwnerIdAndActiveTrueOrderBySortOrderAscIdAsc(
                ownerType,
                ownerId);
        questionRepository.deleteAll(existingQuestions);
        questionRepository.flush();

        if (requests == null) {
            return;
        }

        int questionOrder = 1;
        for (QuestionContentRequest request : requests) {
            validateQuestion(request);
            Question question = new Question(
                    ownerType,
                    ownerId,
                    request.prompt(),
                    request.skill() == null ? Skill.GENERAL : request.skill(),
                    request.topic(),
                    questionOrder++,
                    request.explanation());

            int optionOrder = 1;
            for (var option : request.options()) {
                question.addOption(new AnswerOption(option.label(), option.text(), option.correct(), optionOrder++));
            }
            questionRepository.save(question);
        }
    }

    public void validateRequiredQuestions(List<QuestionContentRequest> requests) {
        if (requests == null || requests.isEmpty()) {
            throw new IllegalArgumentException("At least one question is required");
        }
        requests.forEach(this::validateQuestion);
    }

    private void validateQuestion(QuestionContentRequest request) {
        if (request.options() == null || request.options().size() < 2) {
            throw new IllegalArgumentException("Each question requires at least two answer options");
        }
        long correctCount = request.options().stream().filter(option -> option.correct()).count();
        if (correctCount != 1) {
            throw new IllegalArgumentException("Each question requires exactly one correct answer");
        }
    }
}
