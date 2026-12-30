package com.edify.api.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verifyNoInteractions;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.annotation.Transactional;

import com.edify.api.auth.dto.RegisterRequest;
import com.edify.api.notification.EmailService;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class EmailVerificationServiceTest {

    @Autowired
    private AuthService authService;

    @MockitoBean
    private EmailService emailService;

    @Test
    void newRegistrationIsVerifiedAndDoesNotSendVerificationEmail() {
        var response = authService.register(
                new RegisterRequest("verify1@example.com", "verifyuser1", "password123"));

        assertThat(response.user().emailVerified()).isTrue();
        verifyNoInteractions(emailService);
    }

    @Test
    void invalidTokenIsRejected() {
        assertThatThrownBy(() -> authService.verifyEmail("not-a-real-token"))
                .isInstanceOf(BadCredentialsException.class);
    }
}
