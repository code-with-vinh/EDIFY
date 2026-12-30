package com.edify.api.vocabulary;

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
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import com.edify.api.common.PublishStatus;
import com.edify.api.common.AccessLabel;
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
class VocabularyControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private VocabularyItemRepository vocabularyItemRepository;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtTokenProvider tokenProvider;

    @Test
    void listAndMarkLearnedRequireStudentJwt() throws Exception {
        mockMvc.perform(get("/api/v1/vocabulary"))
                .andExpect(status().is4xxClientError());
    }

    @Test
    void listAndMarkLearnedReturnCurrentLearnerState() throws Exception {
        User user = createStudent("vocab-controller@example.com", "vocabcontroller");
        VocabularyItem item = vocabularyItemRepository.save(item("Allocate"));
        String token = tokenProvider.createToken(user.getId(), user.getEmail(), Set.of(RoleCode.STUDENT));

        mockMvc.perform(get("/api/v1/vocabulary")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].word").value("Allocate"))
                .andExpect(jsonPath("$[0].learned").value(false));

        mockMvc.perform(post("/api/v1/vocabulary/{id}/learned", item.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/v1/vocabulary?learned=true")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(item.getId()))
                .andExpect(jsonPath("$[0].learned").value(true));
    }

    @Test
    void accessTypeFilterAndPremiumDetailAuthorizationAreEnforced() throws Exception {
        User user = createStudent("vocab-access-controller@example.com", "vocabaccesscontroller");
        VocabularyItem free = vocabularyItemRepository.save(item("Open"));
        VocabularyItem premium = item("Locked");
        premium.updateAccessLabel(AccessLabel.PREMIUM);
        premium = vocabularyItemRepository.save(premium);
        String token = tokenProvider.createToken(user.getId(), user.getEmail(), Set.of(RoleCode.STUDENT));

        mockMvc.perform(get("/api/v1/vocabulary?accessType=FREE")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(free.getId()))
                .andExpect(jsonPath("$[0].accessType").value("FREE"))
                .andExpect(jsonPath("$[0].isAccessible").value(true));

        mockMvc.perform(get("/api/v1/vocabulary/{id}", premium.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("PREMIUM_REQUIRED"));
    }

    private User createStudent(String email, String username) {
        Role role = roleRepository.findByCode(RoleCode.STUDENT)
                .orElseGet(() -> roleRepository.save(new Role(RoleCode.STUDENT, "Student")));
        return userRepository.save(new User(email, username, passwordEncoder.encode("password123"), role));
    }

    private VocabularyItem item(String word) {
        return new VocabularyItem(
                "Workplace words",
                word,
                "meaning",
                "/word/",
                "Example sentence.",
                "Example meaning.",
                "B1",
                "Business",
                PublishStatus.PUBLISHED);
    }
}
