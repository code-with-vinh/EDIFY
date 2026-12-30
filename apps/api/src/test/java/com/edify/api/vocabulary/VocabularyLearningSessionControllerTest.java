package com.edify.api.vocabulary;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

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

import com.edify.api.TestFixtures;
import com.edify.api.common.PublishStatus;
import com.edify.api.common.RoleCode;
import com.edify.api.security.JwtTokenProvider;
import com.edify.api.user.RoleRepository;
import com.edify.api.user.UserRepository;
import com.edify.api.vocabulary.dto.CreateVocabularySessionRequest;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class VocabularyLearningSessionControllerTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private VocabularyLearningSessionService sessionService;
    @Autowired private VocabularyItemRepository vocabularyRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private RoleRepository roleRepository;
    @Autowired private PasswordEncoder passwordEncoder;
    @Autowired private JwtTokenProvider tokenProvider;

    @Test
    void sessionEndpointsRequireOwnershipAndRecordItemResponse() throws Exception {
        var owner = TestFixtures.user(userRepository, roleRepository, passwordEncoder, RoleCode.STUDENT, "session-owner-" + System.nanoTime());
        var other = TestFixtures.user(userRepository, roleRepository, passwordEncoder, RoleCode.STUDENT, "session-other-" + System.nanoTime());
        String ownerToken = TestFixtures.token(tokenProvider, owner, RoleCode.STUDENT);
        String otherToken = TestFixtures.token(tokenProvider, other, RoleCode.STUDENT);
        vocabularyRepository.save(new VocabularyItem("Lesson", "Persist", "meaning", "/p/", "example", "vi", "A2", "Business", PublishStatus.PUBLISHED));
        var session = sessionService.create(owner.getId(), new CreateVocabularySessionRequest(null, null, 1, false, null));
        var item = session.items().getFirst();

        mockMvc.perform(get("/api/v1/me/vocabulary-sessions/{id}", session.id())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + otherToken))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/v1/me/vocabulary-sessions/{id}/items/{itemId}/flip", session.id(), item.id())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + ownerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].flipped").value(true));

        mockMvc.perform(post("/api/v1/me/vocabulary-sessions/{id}/items/{itemId}/response", session.id(), item.id())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"response\":\"UNKNOWN\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].response").value("UNKNOWN"));
    }
}
