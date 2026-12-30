package com.edify.api.practice;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import com.edify.api.common.ActivityType;
import com.edify.api.common.RoleCode;
import com.edify.api.common.Skill;
import com.edify.api.question.AnswerOption;
import com.edify.api.question.Question;
import com.edify.api.question.QuestionOwnerType;
import com.edify.api.question.QuestionRepository;
import com.edify.api.question.dto.AttemptAnswerRequest;
import com.edify.api.question.dto.AttemptRequest;
import com.edify.api.quiz.QuizAttemptRepository;
import com.edify.api.user.Role;
import com.edify.api.user.RoleRepository;
import com.edify.api.user.User;
import com.edify.api.user.UserRepository;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class AttemptScoringServiceTest {

    @Autowired
    private AttemptScoringService scoringService;

    @Autowired
    private QuestionRepository questionRepository;

    @Autowired
    private QuizAttemptRepository attemptRepository;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Test
    void scoresOnlyWhenEveryQuestionHasOneAnswer() {
        User user = createStudent("scoring@example.com", "scoringstudent");
        Question first = question("First question", 50L, 1);
        Question second = question("Second question", 50L, 2);

        assertThatThrownBy(() -> scoringService.score(
                user.getId(),
                ActivityType.READING,
                50L,
                QuestionOwnerType.READING_LESSON,
                new AttemptRequest(List.of(answer(first, false)))))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Every question");

        var response = scoringService.score(
                user.getId(),
                ActivityType.READING,
                50L,
                QuestionOwnerType.READING_LESSON,
                new AttemptRequest(List.of(answer(first, true), answer(second, false))));

        assertThat(response.totalQuestions()).isEqualTo(2);
        assertThat(response.correctAnswers()).isEqualTo(1);
        assertThat(response.scorePercent()).isEqualByComparingTo(BigDecimal.valueOf(50).setScale(2));
        assertThat(response.feedback()).hasSize(2);
        assertThat(attemptRepository.countByUserIdAndActivityType(user.getId(), ActivityType.READING)).isEqualTo(1);
    }

    private AttemptAnswerRequest answer(Question question, boolean correct) {
        Long optionId = question.getOptions().stream()
                .filter(option -> option.isCorrect() == correct)
                .findFirst()
                .orElseThrow()
                .getId();
        return new AttemptAnswerRequest(question.getId(), optionId);
    }

    private Question question(String prompt, Long ownerId, int sortOrder) {
        Question question = new Question(
                QuestionOwnerType.READING_LESSON,
                ownerId,
                prompt,
                Skill.READING,
                "Work",
                sortOrder,
                "Check the detail.");
        question.addOption(new AnswerOption("A", "Correct answer", true, 1));
        question.addOption(new AnswerOption("B", "Distractor", false, 2));
        return questionRepository.save(question);
    }

    private User createStudent(String email, String username) {
        Role role = roleRepository.findByCode(RoleCode.STUDENT)
                .orElseGet(() -> roleRepository.save(new Role(RoleCode.STUDENT, "Student")));
        return userRepository.save(new User(email, username, passwordEncoder.encode("password123"), role));
    }
}
