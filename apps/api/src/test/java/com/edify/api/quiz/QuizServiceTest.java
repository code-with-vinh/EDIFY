package com.edify.api.quiz;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import com.edify.api.common.ModuleType;
import com.edify.api.common.PublishStatus;
import com.edify.api.common.RoleCode;
import com.edify.api.common.Skill;
import com.edify.api.progress.ProgressSummaryService;
import com.edify.api.question.AnswerOption;
import com.edify.api.question.Question;
import com.edify.api.question.QuestionOwnerType;
import com.edify.api.question.QuestionRepository;
import com.edify.api.question.dto.AttemptAnswerRequest;
import com.edify.api.question.dto.AttemptRequest;
import com.edify.api.user.Role;
import com.edify.api.user.RoleRepository;
import com.edify.api.user.User;
import com.edify.api.user.UserRepository;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class QuizServiceTest {

    @Autowired
    private QuizService quizService;

    @Autowired
    private QuizRepository quizRepository;

    @Autowired
    private QuestionRepository questionRepository;

    @Autowired
    private ProgressSummaryService progressSummaryService;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Test
    void listFiltersPublishedQuizzesBySkillAndTopic() {
        quizRepository.save(quiz("Grammar basics", Skill.GRAMMAR, "Tenses", PublishStatus.PUBLISHED));
        quizRepository.save(quiz("Reading detail", Skill.READING, "Notices", PublishStatus.PUBLISHED));
        quizRepository.save(quiz("Draft quiz", Skill.GRAMMAR, "Tenses", PublishStatus.DRAFT));

        var grammarQuizzes = quizService.list(Skill.GRAMMAR, "tenses");

        assertThat(grammarQuizzes).hasSize(1);
        assertThat(grammarQuizzes.getFirst().title()).isEqualTo("Grammar basics");
        assertThat(grammarQuizzes.getFirst().skill()).isEqualTo(Skill.GRAMMAR);
    }

    @Test
    void submitAttemptStoresHistoryAndUpdatesProgressRecentScores() {
        User user = createStudent("quiz-service@example.com", "quizservice");
        Quiz quiz = quizRepository.save(quiz("Mixed quiz", Skill.GENERAL, "Daily", PublishStatus.PUBLISHED));
        Question question = questionRepository.save(question(quiz.getId()));
        Long correctOptionId = question.getOptions().stream().filter(AnswerOption::isCorrect).findFirst().orElseThrow().getId();

        var response = quizService.submitAttempt(
                user.getId(),
                quiz.getId(),
                new AttemptRequest(List.of(new AttemptAnswerRequest(question.getId(), correctOptionId))));
        var attempts = quizService.recentAttempts(user.getId());
        var progress = progressSummaryService.getProgress(user.getId());

        assertThat(response.correctAnswers()).isEqualTo(1);
        assertThat(response.scorePercent()).isEqualByComparingTo(BigDecimal.valueOf(100).setScale(2));
        assertThat(attempts).hasSize(1);
        assertThat(progress.recentScores()).hasSize(1);
        assertThat(progress.completedLessonsByModule().get(ModuleType.QUIZ)).isEqualTo(1);
        assertThat(progress.moduleCompletion().get(ModuleType.QUIZ)).isEqualByComparingTo(BigDecimal.valueOf(100).setScale(2));
    }

    private Quiz quiz(String title, Skill skill, String topic, PublishStatus status) {
        return new Quiz(title, skill, topic, "A2", "Short MVP quiz", status);
    }

    private Question question(Long quizId) {
        Question question = new Question(
                QuestionOwnerType.QUIZ,
                quizId,
                "Choose the correct sentence.",
                Skill.GRAMMAR,
                "Daily",
                1,
                "Use the singular verb form.");
        question.addOption(new AnswerOption("A", "She works every day.", true, 1));
        question.addOption(new AnswerOption("B", "She work every day.", false, 2));
        return question;
    }

    private User createStudent(String email, String username) {
        Role role = roleRepository.findByCode(RoleCode.STUDENT)
                .orElseGet(() -> roleRepository.save(new Role(RoleCode.STUDENT, "Student")));
        return userRepository.save(new User(email, username, passwordEncoder.encode("password123"), role));
    }
}
