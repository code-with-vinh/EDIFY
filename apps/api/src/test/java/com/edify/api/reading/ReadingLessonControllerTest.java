package com.edify.api.reading;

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
class ReadingLessonControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ReadingLessonRepository lessonRepository;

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
    void readingEndpointsReturnLessonDetailAndScoredAttempt() throws Exception {
        User user = createStudent("reading-controller@example.com", "readingcontroller");
        ReadingLesson lesson = lessonRepository.save(new ReadingLesson(
                "Office notice",
                "A2",
                "Workplace",
                "Employees must update contact details before 5 P.M.",
                PublishStatus.PUBLISHED));
        Question question = questionRepository.save(question(lesson.getId()));
        Long correctOptionId = question.getOptions().stream().filter(AnswerOption::isCorrect).findFirst().orElseThrow().getId();
        String token = tokenProvider.createToken(user.getId(), user.getEmail(), Set.of(RoleCode.STUDENT));

        mockMvc.perform(get("/api/v1/reading-lessons/{id}", lesson.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.passageContent").value("Employees must update contact details before 5 P.M."))
                .andExpect(jsonPath("$.questions[0].options[0].text").value("Update contact details"));

        mockMvc.perform(post("/api/v1/reading-lessons/{id}/attempts", lesson.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"answers":[{"questionId":%d,"answerOptionId":%d}]}
                                """.formatted(question.getId(), correctOptionId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.scorePercent").value(100.00))
                .andExpect(jsonPath("$.feedback[0].correctOptionId").value(correctOptionId));

        mockMvc.perform(get("/api/v1/reading-lessons")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].completed").value(true));
    }

    private Question question(Long ownerId) {
        Question question = new Question(
                QuestionOwnerType.READING_LESSON,
                ownerId,
                "What should employees do?",
                Skill.READING,
                "Workplace",
                1,
                "The notice asks for contact details.");
        question.addOption(new AnswerOption("A", "Update contact details", true, 1));
        question.addOption(new AnswerOption("B", "Call a client", false, 2));
        return question;
    }

    private User createStudent(String email, String username) {
        Role role = roleRepository.findByCode(RoleCode.STUDENT)
                .orElseGet(() -> roleRepository.save(new Role(RoleCode.STUDENT, "Student")));
        return userRepository.save(new User(email, username, passwordEncoder.encode("password123"), role));
    }
}
