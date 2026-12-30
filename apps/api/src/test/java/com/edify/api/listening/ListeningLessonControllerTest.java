package com.edify.api.listening;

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
class ListeningLessonControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ListeningLessonRepository lessonRepository;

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
    void listeningEndpointsReturnLessonDetailAndScoredAttempt() throws Exception {
        User user = createStudent("listening-controller@example.com", "listeningcontroller");
        ListeningLesson lesson = lessonRepository.save(new ListeningLesson(
                "Copy room directions",
                "A2",
                "Office",
                "/audio/copy-room.mp3",
                "It is beside the reception desk.",
                PublishStatus.PUBLISHED));
        Question question = questionRepository.save(question(QuestionOwnerType.LISTENING_LESSON, lesson.getId(), Skill.LISTENING));
        Long correctOptionId = question.getOptions().stream().filter(AnswerOption::isCorrect).findFirst().orElseThrow().getId();
        String token = tokenProvider.createToken(user.getId(), user.getEmail(), Set.of(RoleCode.STUDENT));

        mockMvc.perform(get("/api/v1/listening-lessons/{id}", lesson.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.audioUrl").value("/audio/copy-room.mp3"))
                .andExpect(jsonPath("$.questions[0].prompt").value("Choose the best response."));

        mockMvc.perform(post("/api/v1/listening-lessons/{id}/attempts", lesson.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"answers":[{"questionId":%d,"answerOptionId":%d}]}
                                """.formatted(question.getId(), correctOptionId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.totalQuestions").value(1))
                .andExpect(jsonPath("$.correctAnswers").value(1))
                .andExpect(jsonPath("$.feedback[0].correct").value(true));

        mockMvc.perform(get("/api/v1/listening-lessons")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].completed").value(true));
    }

    private Question question(QuestionOwnerType ownerType, Long ownerId, Skill skill) {
        Question question = new Question(ownerType, ownerId, "Choose the best response.", skill, "Office", 1, "A place is needed.");
        question.addOption(new AnswerOption("A", "It is beside reception.", true, 1));
        question.addOption(new AnswerOption("B", "No, I copied it.", false, 2));
        return question;
    }

    private User createStudent(String email, String username) {
        Role role = roleRepository.findByCode(RoleCode.STUDENT)
                .orElseGet(() -> roleRepository.save(new Role(RoleCode.STUDENT, "Student")));
        return userRepository.save(new User(email, username, passwordEncoder.encode("password123"), role));
    }
}
