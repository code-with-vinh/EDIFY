package com.edify.api.personalization;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import com.edify.api.TestFixtures;
import com.edify.api.common.RoleCode;
import com.edify.api.security.JwtTokenProvider;
import com.edify.api.user.RoleRepository;
import com.edify.api.user.UserRepository;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class PersonalizationControllerTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private StudyActivityService activityService;
    @Autowired private UserRepository userRepository;
    @Autowired private RoleRepository roleRepository;
    @Autowired private PasswordEncoder passwordEncoder;
    @Autowired private JwtTokenProvider tokenProvider;

    @Test
    void activitiesEndpointReturnsOnlyCurrentUsersActivity() throws Exception {
        var user = TestFixtures.user(userRepository, roleRepository, passwordEncoder, RoleCode.STUDENT, "activities-user-" + System.nanoTime());
        var other = TestFixtures.user(userRepository, roleRepository, passwordEncoder, RoleCode.STUDENT, "activities-other-" + System.nanoTime());
        String token = TestFixtures.token(tokenProvider, user, RoleCode.STUDENT);
        activityService.record(user.getId(), LearningActivityType.VOCABULARY_BOOKMARKED, LearningModule.VOCABULARY,
                PersonalizationContentType.VOCABULARY, 1L, "Own word", "Bookmarked vocabulary: Own word", null, null);
        activityService.record(other.getId(), LearningActivityType.VOCABULARY_BOOKMARKED, LearningModule.VOCABULARY,
                PersonalizationContentType.VOCABULARY, 2L, "Other word", "Other activity", null, null);

        mockMvc.perform(get("/api/v1/me/activities")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].summary").value("Bookmarked vocabulary: Own word"))
                .andExpect(jsonPath("$[0].targetId").value(1));
    }
}
