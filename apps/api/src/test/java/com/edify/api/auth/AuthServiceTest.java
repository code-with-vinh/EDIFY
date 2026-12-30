package com.edify.api.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import com.edify.api.auth.dto.LoginRequest;
import com.edify.api.auth.dto.RegisterRequest;
import com.edify.api.common.RoleCode;
import com.edify.api.exception.DuplicateResourceException;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class AuthServiceTest {

    @Autowired
    private AuthService authService;

    @Test
    void registersAndLogsInStudent() {
        var register = new RegisterRequest("student1@example.com", "student1", "password123");
        var registered = authService.register(register);

        assertThat(registered.token()).isNotBlank();
        assertThat(registered.user().roles()).containsExactlyInAnyOrder(RoleCode.STUDENT);

        var loggedIn = authService.login(new LoginRequest("student1@example.com", "password123"));

        assertThat(loggedIn.token()).isNotBlank();
        assertThat(loggedIn.user().email()).isEqualTo("student1@example.com");
    }

    @Test
    void rejectsDuplicateEmailAndUsername() {
        authService.register(new RegisterRequest("student2@example.com", "student2", "password123"));

        assertThatThrownBy(() -> authService.register(
                new RegisterRequest("student2@example.com", "student3", "password123")))
                .isInstanceOf(DuplicateResourceException.class);

        assertThatThrownBy(() -> authService.register(
                new RegisterRequest("student3@example.com", "student2", "password123")))
                .isInstanceOf(DuplicateResourceException.class);
    }

    @Test
    void locksAccountAfterMaxFailedAttempts() {
        var register = new RegisterRequest("lockout@example.com", "lockoutuser", "password123");
        authService.register(register);

        // Fail login 5 times
        for (int i = 0; i < 5; i++) {
            assertThatThrownBy(() -> authService.login(new LoginRequest("lockout@example.com", "wrongpassword")))
                    .isInstanceOf(org.springframework.security.authentication.BadCredentialsException.class);
        }

        // 6th attempt (even with correct password) should result in locked account
        assertThatThrownBy(() -> authService.login(new LoginRequest("lockout@example.com", "password123")))
                .isInstanceOf(org.springframework.security.authentication.BadCredentialsException.class)
                .hasMessageContaining("locked");
    }
}
