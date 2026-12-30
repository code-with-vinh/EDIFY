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

import com.edify.api.common.PublishStatus;
import com.edify.api.common.RoleCode;
import com.edify.api.security.JwtTokenProvider;
import com.edify.api.user.Role;
import com.edify.api.user.RoleRepository;
import com.edify.api.user.User;
import com.edify.api.user.UserRepository;
import com.edify.api.vocabulary.VocabularyItem;
import com.edify.api.vocabulary.VocabularyItemRepository;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class ContentAuthorizationTest {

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
    void staffCanCreateDraftButCannotPublishAndStudentCannotAccessAdminContent() throws Exception {
        String staffToken = token(RoleCode.STAFF, "staff-content@example.com", "staffcontent");
        String adminToken = token(RoleCode.ADMIN, "admin-content@example.com", "admincontent");
        String studentToken = token(RoleCode.STUDENT, "student-content@example.com", "studentcontent");
        VocabularyItem draft = vocabularyItemRepository.save(vocabulary("approval", PublishStatus.DRAFT));

        mockMvc.perform(post("/api/v1/admin/vocabulary")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + staffToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(vocabularyJson("briefing")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.publishStatus").value("DRAFT"));

        mockMvc.perform(post("/api/v1/admin/vocabulary")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(vocabularyJson("student")))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/v1/admin/content/vocabulary/{id}/publish", draft.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + staffToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/v1/admin/content/vocabulary/{id}/publish", draft.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.publishStatus").value("PUBLISHED"));
    }

    private String token(RoleCode roleCode, String email, String username) {
        Role role = roleRepository.findByCode(roleCode)
                .orElseGet(() -> roleRepository.save(new Role(roleCode, roleCode.name())));
        User user = userRepository.save(new User(email, username, passwordEncoder.encode("password123"), role));
        return tokenProvider.createToken(user.getId(), user.getEmail(), Set.of(roleCode));
    }

    private VocabularyItem vocabulary(String word, PublishStatus status) {
        return new VocabularyItem("Admin words", word, "meaning", null, null, null, "A2", "Work", status);
    }

    private String vocabularyJson(String word) {
        return """
                {
                  "lessonTitle": "Admin words",
                  "word": "%s",
                  "meaning": "meaning",
                  "level": "A2",
                  "topic": "Work"
                }
                """.formatted(word);
    }
}
