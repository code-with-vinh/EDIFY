package com.edify.api.user;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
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

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class UserControllerTest {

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
    void currentUserRequiresAuthenticatedOwner() throws Exception {
        Role role = roleRepository.findByCode(RoleCode.STUDENT)
                .orElseGet(() -> roleRepository.save(new Role(RoleCode.STUDENT, "Student")));
        User user = userRepository.save(new User(
                "student6@example.com",
                "student6",
                passwordEncoder.encode("password123"),
                role));
        String token = tokenProvider.createToken(user.getId(), user.getEmail(), Set.of(RoleCode.STUDENT));

        mockMvc.perform(get("/api/v1/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("student6@example.com"));
    }

    @Test
    void updateProfileChangesUsernameForCurrentUser() throws Exception {
        Role role = roleRepository.findByCode(RoleCode.STUDENT)
                .orElseGet(() -> roleRepository.save(new Role(RoleCode.STUDENT, "Student")));
        User user = userRepository.save(new User(
                "student7@example.com",
                "student7",
                passwordEncoder.encode("password123"),
                role));
        String token = tokenProvider.createToken(user.getId(), user.getEmail(), Set.of(RoleCode.STUDENT));

        mockMvc.perform(patch("/api/v1/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username":"student7_new"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("student7_new"));
    }

    @Test
    void updateProfileRejectsDuplicateUsername() throws Exception {
        Role role = roleRepository.findByCode(RoleCode.STUDENT)
                .orElseGet(() -> roleRepository.save(new Role(RoleCode.STUDENT, "Student")));
        userRepository.save(new User(
                "taken@example.com",
                "taken_name",
                passwordEncoder.encode("password123"),
                role));
        User user = userRepository.save(new User(
                "student8@example.com",
                "student8",
                passwordEncoder.encode("password123"),
                role));
        String token = tokenProvider.createToken(user.getId(), user.getEmail(), Set.of(RoleCode.STUDENT));

        mockMvc.perform(patch("/api/v1/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username":"taken_name"}
                                """))
                .andExpect(status().isConflict());
    }
}
