package com.edify.api.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.annotation.Transactional;

import com.edify.api.auth.dto.LoginRequest;
import com.edify.api.auth.dto.PasswordResetConfirmRequest;
import com.edify.api.auth.dto.PasswordResetRequest;
import com.edify.api.auth.dto.RegisterRequest;
import com.edify.api.notification.EmailService;
import com.edify.api.user.User;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class PasswordResetServiceTest {

    @Autowired
    private AuthService authService;

    @Autowired
    private RefreshTokenRepository refreshTokenRepository;

    @MockitoBean
    private EmailService emailService;

    @Test
    void resetFlowAllowsLoginWithNewPassword() {
        authService.register(new RegisterRequest("reset1@example.com", "resetuser1", "password123"));

        authService.requestPasswordReset(new PasswordResetRequest("reset1@example.com"));

        String token = captureResetToken("reset1@example.com");
        authService.confirmPasswordReset(new PasswordResetConfirmRequest(token, "newpassword456"));

        var loggedIn = authService.login(new LoginRequest("reset1@example.com", "newpassword456"));
        assertThat(loggedIn.token()).isNotBlank();
    }

    @Test
    void requestForUnknownEmailDoesNotSendEmail() {
        authService.requestPasswordReset(new PasswordResetRequest("nobody@example.com"));
        verifyNoInteractions(emailService);
    }

    @Test
    void tokenCannotBeUsedTwice() {
        authService.register(new RegisterRequest("reset2@example.com", "resetuser2", "password123"));
        authService.requestPasswordReset(new PasswordResetRequest("reset2@example.com"));

        String token = captureResetToken("reset2@example.com");
        authService.confirmPasswordReset(new PasswordResetConfirmRequest(token, "newpassword456"));

        assertThatThrownBy(() -> authService.confirmPasswordReset(
                new PasswordResetConfirmRequest(token, "anotherpass789")))
                .isInstanceOf(BadCredentialsException.class);
    }

    @Test
    void invalidTokenIsRejected() {
        assertThatThrownBy(() -> authService.confirmPasswordReset(
                new PasswordResetConfirmRequest("not-a-real-token", "newpassword456")))
                .isInstanceOf(BadCredentialsException.class);
    }

    @Test
    void passwordResetRevokesExistingRefreshTokens() {
        authService.register(new RegisterRequest("reset3@example.com", "resetuser3", "password123"));
        User user = authService.getUserByEmail("reset3@example.com");
        String refreshToken = authService.generateRefreshTokenCookie(user).getValue();
        assertThat(refreshTokenRepository.findByToken(refreshToken)).isPresent();

        authService.requestPasswordReset(new PasswordResetRequest("reset3@example.com"));
        String resetToken = captureResetToken("reset3@example.com");

        authService.confirmPasswordReset(new PasswordResetConfirmRequest(resetToken, "newpassword456"));

        assertThat(refreshTokenRepository.findByToken(refreshToken)).isEmpty();
        assertThatThrownBy(() -> authService.refresh(refreshToken, new MockHttpServletResponse()))
                .isInstanceOf(BadCredentialsException.class);
    }

    private String captureResetToken(String email) {
        ArgumentCaptor<String> linkCaptor = ArgumentCaptor.forClass(String.class);
        verify(emailService).sendPasswordResetEmail(eq(email), linkCaptor.capture());
        String link = linkCaptor.getValue();
        return link.substring(link.indexOf("token=") + "token=".length());
    }
}
