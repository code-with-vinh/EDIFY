package com.edify.api.progress;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.Instant;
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

import com.edify.api.common.ModuleType;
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
class DashboardControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private UserProgressRepository userProgressRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtTokenProvider tokenProvider;

    @Test
    void dashboardRequiresAuthentication() throws Exception {
        mockMvc.perform(get("/api/v1/dashboard"))
                .andExpect(status().is4xxClientError());
    }

    @Test
    void dashboardReturnsCurrentStudentProgress() throws Exception {
        Role role = roleRepository.findByCode(RoleCode.STUDENT)
                .orElseGet(() -> roleRepository.save(new Role(RoleCode.STUDENT, "Student")));
        User user = userRepository.save(new User(
                "dashboard-student@example.com",
                "dashboardstudent",
                passwordEncoder.encode("password123"),
                role));
        userProgressRepository.save(new UserProgress(
                user,
                ModuleType.VOCABULARY,
                8,
                0,
                10,
                BigDecimal.valueOf(80),
                Instant.parse("2026-05-14T07:00:00Z")));
        String token = tokenProvider.createToken(user.getId(), user.getEmail(), Set.of(RoleCode.STUDENT));

        mockMvc.perform(get("/api/v1/dashboard")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.progress.learnedVocabularyCount").value(8))
                .andExpect(jsonPath("$.progress.moduleCompletion.VOCABULARY").value(80))
                .andExpect(jsonPath("$.nextActivity.moduleType").value("VOCABULARY"))
                .andExpect(jsonPath("$.vocabularyReview").exists())
                .andExpect(jsonPath("$.lastActivities").isArray());
    }

    @Test
    void meDashboardAliasReturnsStudentDashboardSummary() throws Exception {
        Role role = roleRepository.findByCode(RoleCode.STUDENT)
                .orElseGet(() -> roleRepository.save(new Role(RoleCode.STUDENT, "Student")));
        User user = userRepository.save(new User(
                "me-dashboard-student@example.com",
                "medashboardstudent",
                passwordEncoder.encode("password123"),
                role));
        String token = tokenProvider.createToken(user.getId(), user.getEmail(), Set.of(RoleCode.STUDENT));

        mockMvc.perform(get("/api/v1/me/dashboard")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.welcomeMessage").value("Welcome back"))
                .andExpect(jsonPath("$.todayTarget").exists())
                .andExpect(jsonPath("$.progress.vocabulary").exists());
    }
}
