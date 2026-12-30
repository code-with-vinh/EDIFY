package com.edify.api.grammar;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import com.edify.api.common.PublishStatus;
import com.edify.api.common.RoleCode;
import com.edify.api.security.JwtTokenProvider;
import com.edify.api.user.Role;
import com.edify.api.user.RoleRepository;
import com.edify.api.user.User;
import com.edify.api.user.UserRepository;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class GrammarLessonControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private GrammarLessonRepository grammarLessonRepository;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtTokenProvider tokenProvider;

    @Test
    void grammarEndpointsRequireStudentJwt() throws Exception {
        mockMvc.perform(get("/api/v1/grammar-lessons"))
                .andExpect(status().is4xxClientError());
    }

    @Test
    void listDetailAndCompleteCurrentLearnerLesson() throws Exception {
        User user = createStudent("grammar-controller@example.com", "grammarcontroller");
        GrammarLesson lesson = grammarLessonRepository.save(new GrammarLesson(
                "Past simple",
                "A2",
                "Storytelling",
                List.of("Use past simple for finished actions."),
                List.of("She called yesterday."),
                PublishStatus.PUBLISHED));
        String token = tokenProvider.createToken(user.getId(), user.getEmail(), Set.of(RoleCode.STUDENT));

        mockMvc.perform(get("/api/v1/grammar-lessons")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].title").value("Past simple"))
                .andExpect(jsonPath("$[0].completed").value(false));

        mockMvc.perform(get("/api/v1/grammar-lessons/{id}", lesson.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.explanationBlocks[0]").value("Use past simple for finished actions."));

        mockMvc.perform(post("/api/v1/grammar-lessons/{id}/complete", lesson.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.xpEarned").exists())
                .andExpect(jsonPath("$.nonLaEarned").exists());

        mockMvc.perform(get("/api/v1/grammar-lessons")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].completed").value(true));
    }

    private User createStudent(String email, String username) {
        Role role = roleRepository.findByCode(RoleCode.STUDENT)
                .orElseGet(() -> roleRepository.save(new Role(RoleCode.STUDENT, "Student")));
        return userRepository.save(new User(email, username, passwordEncoder.encode("password123"), role));
    }
}
