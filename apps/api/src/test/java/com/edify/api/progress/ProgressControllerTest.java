package com.edify.api.progress;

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
class ProgressControllerTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private UserRepository userRepository;
    @Autowired private RoleRepository roleRepository;
    @Autowired private PasswordEncoder passwordEncoder;
    @Autowired private JwtTokenProvider tokenProvider;

    @Test
    void progressEndpointReturnsCorrectedDtoShapeAndRecordsViewActivity() throws Exception {
        var user = TestFixtures.user(userRepository, roleRepository, passwordEncoder, RoleCode.STUDENT, "progress-controller-" + System.nanoTime());
        String token = TestFixtures.token(tokenProvider, user, RoleCode.STUDENT);

        mockMvc.perform(get("/api/v1/progress/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.vocabulary.studiedWords").value(0))
                .andExpect(jsonPath("$.modules").isArray())
                .andExpect(jsonPath("$.lastActivities[0].activityType").value("PROGRESS_VIEWED"))
                .andExpect(jsonPath("$.generatedAt").exists());
    }

    @Test
    void meProgressAliasReturnsSameDtoShape() throws Exception {
        var user = TestFixtures.user(userRepository, roleRepository, passwordEncoder, RoleCode.STUDENT, "me-progress-controller-" + System.nanoTime());
        String token = TestFixtures.token(tokenProvider, user, RoleCode.STUDENT);

        mockMvc.perform(get("/api/v1/me/progress")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.vocabulary.masteryPercentage").exists())
                .andExpect(jsonPath("$.lastActivityByModule").exists());
    }
}
