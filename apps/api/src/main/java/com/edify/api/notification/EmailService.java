package com.edify.api.notification;

/**
 * Outbound email abstraction. The default implementation sends via SMTP when a
 * mail server is configured ({@code spring.mail.host}); otherwise it logs the
 * message so local/dev flows work without an SMTP dependency.
 */
public interface EmailService {

    void sendPasswordResetEmail(String to, String resetLink);

    void sendVerificationEmail(String to, String verifyLink);
}
