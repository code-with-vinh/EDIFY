package com.edify.api.content;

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
class ContentValidationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtTokenProvider tokenProvider;

    @Test
    void quizDraftRejectsQuestionsWithoutExactlyOneCorrectAnswer() throws Exception {
        String adminToken = token(RoleCode.ADMIN, "validation-admin@example.com", "validationadmin");

        mockMvc.perform(post("/api/v1/admin/quiz")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Invalid quiz",
                                  "skill": "GRAMMAR",
                                  "topic": "Tenses",
                                  "level": "A2",
                                  "questions": [
                                    {
                                      "prompt": "Choose the correct sentence.",
                                      "skill": "GRAMMAR",
                                      "options": [
                                        {"label": "A", "text": "She work.", "correct": false},
                                        {"label": "B", "text": "She works.", "correct": false}
                                      ]
                                    }
                                  ]
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Each question requires exactly one correct answer"));
    }

    private String token(RoleCode roleCode, String email, String username) {
        Role role = roleRepository.findByCode(roleCode)
                .orElseGet(() -> roleRepository.save(new Role(roleCode, roleCode.name())));
        User user = userRepository.save(new User(email, username, passwordEncoder.encode("password123"), role));
        return tokenProvider.createToken(user.getId(), user.getEmail(), Set.of(roleCode));
    }
}
