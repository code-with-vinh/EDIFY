package com.edify.api.content;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.assertj.core.api.Assertions.assertThat;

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
import com.edify.api.vocabulary.VocabularyItem;
import com.edify.api.vocabulary.VocabularyItemRepository;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class AdminContentControllerTest {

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

    @Autowired
    private VocabularyItemRepository vocabularyItemRepository;

    @Test
    void adminCanCreateUpdatePublishAndArchiveVocabularyWhileLearnerOnlySeesPublishedContent() throws Exception {
        String adminToken = token(RoleCode.ADMIN, "admin-crud@example.com", "admincrud");
        String studentToken = token(RoleCode.STUDENT, "student-crud@example.com", "studentcrud");

        String created = mockMvc.perform(post("/api/v1/admin/vocabulary")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(vocabularyJson("draftword")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.publishStatus").value("DRAFT"))
                .andReturn()
                .getResponse()
                .getContentAsString();
        Long id = Long.valueOf(created.replaceAll(".*\"id\":(\\d+).*", "$1"));

        mockMvc.perform(put("/api/v1/admin/vocabulary/{id}", id)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(vocabularyJson("updatedword")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.word").value("updatedword"));

        mockMvc.perform(get("/api/v1/vocabulary")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.word == 'updatedword')]").isEmpty());

        mockMvc.perform(post("/api/v1/admin/content/vocabulary/{id}/publish", id)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.publishStatus").value("PUBLISHED"));

        mockMvc.perform(get("/api/v1/vocabulary")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.word == 'updatedword')]").exists());

        mockMvc.perform(delete("/api/v1/admin/content/vocabulary/{id}", id)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isNoContent());

        mockMvc.perform(post("/api/v1/admin/content/vocabulary/{id}/publish", id)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isBadRequest());

        mockMvc.perform(put("/api/v1/admin/vocabulary/{id}", id)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(vocabularyJson("archivedword")))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/v1/admin/vocabulary")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(vocabularyJson("bulkpublishword")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.publishStatus").value("DRAFT"));

        VocabularyItem invalidDraft = vocabularyItemRepository.save(new VocabularyItem(
                "Admin words",
                "invalidbulkword",
                " ",
                "/invalid/",
                "Example sentence.",
                "Example meaning.",
                "A2",
                "Work",
                com.edify.api.common.PublishStatus.DRAFT));

        mockMvc.perform(post("/api/v1/admin/content/vocabulary/publish-all")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.publishedCount").value(1))
                .andExpect(jsonPath("$.deletedInvalidCount").value(1))
                .andExpect(jsonPath("$.published[0].publishStatus").value("PUBLISHED"));

        assertThat(vocabularyItemRepository.findById(invalidDraft.getId())).isEmpty();

        mockMvc.perform(get("/api/v1/vocabulary")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.word == 'bulkpublishword')]").exists());

        mockMvc.perform(get("/api/v1/vocabulary")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.word == 'updatedword')]").isEmpty());
    }

    private String token(RoleCode roleCode, String email, String username) {
        Role role = roleRepository.findByCode(roleCode)
                .orElseGet(() -> roleRepository.save(new Role(roleCode, roleCode.name())));
        User user = userRepository.save(new User(email, username, passwordEncoder.encode("password123"), role));
        return tokenProvider.createToken(user.getId(), user.getEmail(), Set.of(roleCode));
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
