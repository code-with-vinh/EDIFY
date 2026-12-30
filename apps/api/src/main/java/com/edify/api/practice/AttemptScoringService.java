package com.edify.api.practice;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.edify.api.common.ActivityType;
import com.edify.api.question.AnswerOption;
import com.edify.api.question.Question;
import com.edify.api.question.QuestionOwnerType;
import com.edify.api.question.QuestionRepository;
import com.edify.api.question.dto.AttemptFeedbackResponse;
import com.edify.api.question.dto.AttemptRequest;
import com.edify.api.question.dto.AttemptResponse;
import com.edify.api.quiz.QuizAttempt;
import com.edify.api.quiz.QuizAttemptRepository;
import com.edify.api.user.User;
import com.edify.api.user.UserRepository;

@Service
public class AttemptScoringService {

    private final QuestionRepository questionRepository;
    private final QuizAttemptRepository quizAttemptRepository;
    private final UserRepository userRepository;

    public AttemptScoringService(
            QuestionRepository questionRepository,
            QuizAttemptRepository quizAttemptRepository,
            UserRepository userRepository) {
        this.questionRepository = questionRepository;
        this.quizAttemptRepository = quizAttemptRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public AttemptResponse score(
            UUID userId,
            ActivityType activityType,
            Long activityId,
            QuestionOwnerType ownerType,
            AttemptRequest request) {
        List<Question> questions = questionRepository
                .findByOwnerTypeAndOwnerIdAndActiveTrueOrderBySortOrderAscIdAsc(ownerType, activityId);
        if (questions.isEmpty()) {
            throw new IllegalArgumentException("Practice lesson has no active questions");
        }

        Map<Long, Long> submittedAnswers = request.answers().stream()
                .collect(Collectors.toMap(
                        answer -> answer.questionId(),
                        answer -> answer.answerOptionId(),
                        (first, duplicate) -> first,
                        LinkedHashMap::new));
        if (submittedAnswers.size() != questions.size()) {
            throw new IllegalArgumentException("Every question requires one answer");
        }

        Map<Long, Question> questionsById = questions.stream()
                .collect(Collectors.toMap(Question::getId, Function.identity()));
        if (!questionsById.keySet().equals(submittedAnswers.keySet())) {
            throw new IllegalArgumentException("Submitted answers must match the lesson questions");
        }

        int correctCount = 0;
        Map<String, Long> selectedSnapshot = new LinkedHashMap<>();
        Map<String, Boolean> correctnessSnapshot = new LinkedHashMap<>();
        List<AttemptFeedbackResponse> feedback = questions.stream()
                .map(question -> {
                    Long selectedOptionId = submittedAnswers.get(question.getId());
                    AnswerOption correctOption = correctOption(question);
                    boolean correct = correctOption.getId().equals(selectedOptionId);
                    if (correct) {
                        correctnessSnapshot.put(String.valueOf(question.getId()), true);
                    } else {
                        correctnessSnapshot.put(String.valueOf(question.getId()), false);
                    }
                    selectedSnapshot.put(String.valueOf(question.getId()), selectedOptionId);
                    ensureOptionBelongsToQuestion(question, selectedOptionId);
                    return new AttemptFeedbackResponse(
                            question.getId(),
                            selectedOptionId,
                            correctOption.getId(),
                            correct);
                })
                .toList();

        correctCount = Math.toIntExact(feedback.stream().filter(AttemptFeedbackResponse::correct).count());
        BigDecimal scorePercent = BigDecimal.valueOf(correctCount)
                .multiply(BigDecimal.valueOf(100))
                .divide(BigDecimal.valueOf(questions.size()), 2, RoundingMode.HALF_UP);

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("Current user was not found"));
        QuizAttempt attempt = quizAttemptRepository.save(new QuizAttempt(
                user,
                activityType,
                activityId,
                selectedSnapshot,
                correctnessSnapshot,
                questions.size(),
                correctCount,
                scorePercent));

        return new AttemptResponse(
                String.valueOf(attempt.getId()),
                questions.size(),
                correctCount,
                scorePercent,
                feedback);
    }

    private AnswerOption correctOption(Question question) {
        return question.getOptions().stream()
                .filter(AnswerOption::isCorrect)
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Question has no correct answer"));
    }

    private void ensureOptionBelongsToQuestion(Question question, Long selectedOptionId) {
        boolean belongs = question.getOptions().stream().anyMatch(option -> option.getId().equals(selectedOptionId));
        if (!belongs) {
            throw new IllegalArgumentException("Selected answer does not belong to its question");
        }
    }
}
