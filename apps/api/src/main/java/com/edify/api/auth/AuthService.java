package com.edify.api.auth;

import java.time.Duration;
import java.time.Instant;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Set;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.edify.api.auth.dto.AuthResponse;
import com.edify.api.auth.dto.LoginRequest;
import com.edify.api.auth.dto.PasswordResetConfirmRequest;
import com.edify.api.auth.dto.PasswordResetRequest;
import com.edify.api.auth.dto.RegisterRequest;
import com.edify.api.common.RoleCode;
import com.edify.api.exception.DuplicateResourceException;
import com.edify.api.notification.EmailService;
import com.edify.api.security.JwtTokenProvider;
import com.edify.api.user.Role;
import com.edify.api.user.RoleRepository;
import com.edify.api.user.User;
import com.edify.api.user.UserProfileResponse;
import com.edify.api.user.UserRepository;
import com.edify.api.user.UserStatus;

import jakarta.servlet.http.HttpServletResponse;

@Service
public class AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthService.class);
    private static final int MAX_FAILED_ATTEMPTS = 5;
    private static final Duration LOCK_DURATION = Duration.ofMinutes(15);
    private static final Duration PASSWORD_RESET_TTL = Duration.ofHours(1);
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider tokenProvider;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordResetTokenRepository passwordResetTokenRepository;
    private final EmailVerificationTokenRepository emailVerificationTokenRepository;
    private final EmailService emailService;
    private final String frontendBaseUrl;

    public AuthService(
            UserRepository userRepository,
            RoleRepository roleRepository,
            PasswordEncoder passwordEncoder,
            JwtTokenProvider tokenProvider,
            RefreshTokenRepository refreshTokenRepository,
            PasswordResetTokenRepository passwordResetTokenRepository,
            EmailVerificationTokenRepository emailVerificationTokenRepository,
            EmailService emailService,
            @Value("${app.frontend.base-url:http://localhost:3000}") String frontendBaseUrl
    ) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
        this.tokenProvider = tokenProvider;
        this.refreshTokenRepository = refreshTokenRepository;
        this.passwordResetTokenRepository = passwordResetTokenRepository;
        this.emailVerificationTokenRepository = emailVerificationTokenRepository;
        this.emailService = emailService;
        this.frontendBaseUrl = frontendBaseUrl;
    }

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        if (userRepository.existsByEmailIgnoreCase(request.email())) {
            throw new DuplicateResourceException("Email is already in use");
        }

        if (userRepository.existsByUsernameIgnoreCase(request.username())) {
            throw new DuplicateResourceException("Username is already in use");
        }

        Role studentRole = roleRepository.findByCode(RoleCode.STUDENT)
                .orElseGet(() -> roleRepository.save(new Role(RoleCode.STUDENT, "Student")));
        User user = new User(
                request.email().trim().toLowerCase(),
                request.username().trim(),
                passwordEncoder.encode(request.password()),
                studentRole);
        user.verifyEmail();

        User saved = userRepository.save(user);

        return issueToken(saved);
    }

    @Transactional
    public AuthResponse login(LoginRequest request) {
        User user = userRepository.findByEmailIgnoreCase(request.emailOrUsername())
                .or(() -> userRepository.findByUsernameIgnoreCase(request.emailOrUsername()))
                .orElseThrow(() -> new BadCredentialsException("Invalid credentials"));

        if (user.isAccountLocked()) {
            log.warn("Login attempt on locked account: {}", user.getEmail());
            throw new BadCredentialsException("Account is temporarily locked. Please try again later.");
        }

        if (user.getStatus() != UserStatus.ACTIVE || !passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            user.recordFailedLogin(MAX_FAILED_ATTEMPTS, LOCK_DURATION);
            if (user.isAccountLocked()) {
                log.warn("Account locked after {} failed attempts: {}", MAX_FAILED_ATTEMPTS, user.getEmail());
            }
            throw new BadCredentialsException("Invalid credentials");
        }

        user.resetFailedLoginAttempts();
        user.recordLogin();
        return issueToken(user);
    }

    @Transactional
    public void requestPasswordReset(PasswordResetRequest request) {
        // Always behave the same regardless of whether the email exists, so we
        // never reveal which addresses are registered.
        userRepository.findByEmailIgnoreCase(request.email()).ifPresent(user -> {
            if (user.getStatus() != UserStatus.ACTIVE) {
                return;
            }
            passwordResetTokenRepository.deleteByUserId(user.getId());

            String rawToken = generateRawToken();
            String tokenHash = sha256Hex(rawToken);
            passwordResetTokenRepository.save(
                    new PasswordResetToken(user, tokenHash, Instant.now().plus(PASSWORD_RESET_TTL)));

            String resetLink = frontendBaseUrl + "/reset-password?token=" + rawToken;
            emailService.sendPasswordResetEmail(user.getEmail(), resetLink);
        });
    }

    @Transactional
    public void confirmPasswordReset(PasswordResetConfirmRequest request) {
        String tokenHash = sha256Hex(request.token());
        PasswordResetToken resetToken = passwordResetTokenRepository.findByTokenHash(tokenHash)
                .orElseThrow(() -> new BadCredentialsException("Invalid or expired reset token"));

        if (resetToken.isUsed() || resetToken.isExpired()) {
            throw new BadCredentialsException("Invalid or expired reset token");
        }

        User user = resetToken.getUser();
        user.changePassword(passwordEncoder.encode(request.newPassword()));
        resetToken.markUsed();

        // Invalidate all active sessions: revoke refresh tokens for this user.
        refreshTokenRepository.deleteByUserId(user.getId());
        log.info("Password reset completed for user {}", user.getId());
    }

    @Transactional
    public void verifyEmail(String token) {
        String tokenHash = sha256Hex(token);
        EmailVerificationToken verificationToken = emailVerificationTokenRepository.findByTokenHash(tokenHash)
                .orElseThrow(() -> new BadCredentialsException("Invalid or expired verification token"));

        if (verificationToken.isUsed() || verificationToken.isExpired()) {
            throw new BadCredentialsException("Invalid or expired verification token");
        }

        verificationToken.getUser().verifyEmail();
        verificationToken.markUsed();
        log.info("Email verified for user {}", verificationToken.getUser().getId());
    }

    private static String generateRawToken() {
        byte[] bytes = new byte[32];
        SECURE_RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private static String sha256Hex(String value) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(value.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (java.security.NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 not available", ex);
        }
    }

    private AuthResponse issueToken(User user) {
        Set<RoleCode> roles = user.getRoles().stream()
                .map(Role::getCode)
                .collect(java.util.stream.Collectors.toUnmodifiableSet());
        String token = tokenProvider.createToken(user.getId(), user.getEmail(), roles);
        return new AuthResponse(token, UserProfileResponse.from(user));
    }

    public User getUserByEmail(String email) {
        return userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new IllegalArgumentException("User not found"));
    }

    @Transactional
    public ResponseCookie generateRefreshTokenCookie(User user) {
        String token = UUID.randomUUID().toString();
        Instant expiryDate = Instant.now().plus(Duration.ofDays(7));
        RefreshToken refreshToken = new RefreshToken(user, token, expiryDate);

        refreshTokenRepository.deleteByUserId(user.getId());
        refreshTokenRepository.save(refreshToken);

        return ResponseCookie.from("refreshToken", token)
                .httpOnly(true)
                .secure(true)
                .path("/api/v1/auth")
                .maxAge(Duration.ofDays(7))
                .sameSite("Lax")
                .build();
    }

    public ResponseCookie deleteRefreshTokenCookie() {
        return ResponseCookie.from("refreshToken", "")
                .httpOnly(true)
                .secure(true)
                .path("/api/v1/auth")
                .maxAge(0)
                .sameSite("Lax")
                .build();
    }

    @Transactional
    public AuthResponse refresh(String token, HttpServletResponse response) {
        RefreshToken refreshToken = refreshTokenRepository.findByToken(token)
                .orElseThrow(() -> new BadCredentialsException("Invalid refresh token"));

        if (refreshToken.isRevoked() || refreshToken.isExpired()) {
            refreshTokenRepository.deleteByUserId(refreshToken.getUser().getId());
            throw new BadCredentialsException("Refresh token is expired or revoked");
        }

        User user = refreshToken.getUser();
        AuthResponse authResponse = issueToken(user);

        ResponseCookie cookie = generateRefreshTokenCookie(user);
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());

        return authResponse;
    }

    @Transactional
    public void logout(String token, HttpServletResponse response) {
        if (token != null && !token.isBlank()) {
            refreshTokenRepository.findByToken(token).ifPresent(refreshToken -> {
                refreshTokenRepository.deleteByUserId(refreshToken.getUser().getId());
            });
        }
        ResponseCookie cookie = deleteRefreshTokenCookie();
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
    }
}
