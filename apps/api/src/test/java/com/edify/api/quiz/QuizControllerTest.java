package com.edify.api.quiz;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Set;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import com.edify.api.common.PublishStatus;
import com.edify.api.common.RoleCode;
import com.edify.api.common.Skill;
import com.edify.api.question.AnswerOption;
import com.edify.api.question.Question;
import com.edify.api.question.QuestionOwnerType;
import com.edify.api.question.QuestionRepository;
import com.edify.api.security.JwtTokenProvider;
import com.edify.api.user.Role;
import com.edify.api.user.RoleRepository;
import com.edify.api.user.User;
import com.edify.api.user.UserRepository;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class QuizControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private QuizRepository quizRepository;

    @Autowired
    private QuestionRepository questionRepository;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtTokenProvider tokenProvider;

    @Test
    void quizEndpointsRequireStudentJwt() throws Exception {
        mockMvc.perform(get("/api/v1/quizzes"))
                .andExpect(status().is4xxClientError());
    }

    @Test
    void listDetailAndSubmitQuizAttempt() throws Exception {
        User user = createStudent("quiz-controller@example.com", "quizcontroller");
        Quiz quiz = quizRepository.save(new Quiz(
                "Grammar check",
                Skill.GRAMMAR,
                "Tenses",
                "A2",
                "Check common tense patterns.",
                PublishStatus.PUBLISHED));
        Question question = questionRepository.save(question(quiz.getId()));
        Long correctOptionId = question.getOptions().stream().filter(AnswerOption::isCorrect).findFirst().orElseThrow().getId();
        String token = tokenProvider.createToken(user.getId(), user.getEmail(), Set.of(RoleCode.STUDENT));

        mockMvc.perform(get("/api/v1/quizzes?skill=GRAMMAR&topic=tenses")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].title").value("Grammar check"))
                .andExpect(jsonPath("$[0].skill").value("GRAMMAR"));

        mockMvc.perform(get("/api/v1/quizzes/{id}", quiz.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.description").value("Check common tense patterns."))
                .andExpect(jsonPath("$.questions[0].prompt").value("Choose the correct sentence."));

        mockMvc.perform(post("/api/v1/quizzes/{id}/attempts", quiz.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"answers":[{"questionId":%d,"answerOptionId":%d}]}
                                """.formatted(question.getId(), correctOptionId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.totalQuestions").value(1))
                .andExpect(jsonPath("$.correctAnswers").value(1))
                .andExpect(jsonPath("$.feedback[0].correct").value(true));
    }

    private Question question(Long quizId) {
        Question question = new Question(
                QuestionOwnerType.QUIZ,
                quizId,
                "Choose the correct sentence.",
                Skill.GRAMMAR,
                "Tenses",
                1,
                "Use the third-person singular form.");
        question.addOption(new AnswerOption("A", "He studies English.", true, 1));
        question.addOption(new AnswerOption("B", "He study English.", false, 2));
        return question;
    }

    private User createStudent(String email, String username) {
        Role role = roleRepository.findByCode(RoleCode.STUDENT)
                .orElseGet(() -> roleRepository.save(new Role(RoleCode.STUDENT, "Student")));
        return userRepository.save(new User(email, username, passwordEncoder.encode("password123"), role));
    }
}
