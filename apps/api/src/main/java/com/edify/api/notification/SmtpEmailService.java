package com.edify.api.notification;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

import jakarta.mail.internet.MimeMessage;

/**
 * Sends email through {@link JavaMailSender} when SMTP is configured. When no
 * mail sender bean is present (no {@code spring.mail.host}), it logs instead,
 * which keeps dev and test environments running without a real mail server.
 */
@Service
public class SmtpEmailService implements EmailService {

    private static final Logger log = LoggerFactory.getLogger(SmtpEmailService.class);

    private final ObjectProvider<JavaMailSender> mailSenderProvider;
    private final String fromAddress;

    public SmtpEmailService(
            ObjectProvider<JavaMailSender> mailSenderProvider,
            @Value("${app.mail.from:no-reply@edify.local}") String fromAddress) {
        this.mailSenderProvider = mailSenderProvider;
        this.fromAddress = fromAddress;
    }

    @Override
    public void sendPasswordResetEmail(String to, String resetLink) {
        String subject = "EDIFY password reset";
        String textBody = """
                You requested to reset your EDIFY password.

                Open the link below to choose a new password. The link expires in 1 hour:
                %s

                If you did not request this, you can safely ignore this email.
                """.formatted(resetLink);
        String htmlBody = renderEmail(
                "Password reset",
                "Choose a new EDIFY password",
                "We received a request to reset your password. Use the secure button below to continue.",
                "Reset password",
                resetLink,
                "This link expires in 1 hour. If you did not request this, you can safely ignore this email.");
        send(to, subject, textBody, htmlBody);
    }

    @Override
    public void sendVerificationEmail(String to, String verifyLink) {
        String subject = "Your EDIFY account has been created";
        String textBody = """
                Welcome to EDIFY! Your account has been created successfully.

                Please confirm your email address by opening the link below. The link expires in 24 hours:
                %s

                If you did not create this account, you can safely ignore this email.
                """.formatted(verifyLink);
        String htmlBody = renderEmail(
                "Account created",
                "Welcome to EDIFY",
                "Your learning account has been created successfully. Confirm your email address to keep your account secure.",
                "Verify email",
                verifyLink,
                "This link expires in 24 hours. If you did not create this account, you can safely ignore this email.");
        send(to, subject, textBody, htmlBody);
    }

    private void send(String to, String subject, String textBody, String htmlBody) {
        JavaMailSender mailSender = mailSenderProvider.getIfAvailable();
        if (mailSender == null) {
            log.info("[email:disabled] to={} subject=\"{}\" (configure spring.mail.* to send for real)", to, subject);
            return;
        }
        try {
            MimeMessage message = mailSender.createMimeMessage();
            // Multipart mode is required when setting both plain-text and HTML
            // alternatives via setText(textBody, htmlBody).
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
            helper.setFrom(fromAddress);
            helper.setTo(to);
            helper.setSubject(subject);
            helper.setText(textBody, htmlBody);
            mailSender.send(message);
            log.info("[email:sent] to={} subject=\"{}\"", to, subject);
        } catch (Exception ex) {
            // Never let email delivery failures break the calling flow.
            log.error("[email:error] failed to send to={} subject=\"{}\"", to, subject, ex);
        }
    }

    private String renderEmail(
            String eyebrow,
            String title,
            String intro,
            String actionLabel,
            String actionUrl,
            String note) {
        return """
                <!doctype html>
                <html lang="en">
                  <head>
                    <meta charset="utf-8">
                    <meta name="viewport" content="width=device-width, initial-scale=1">
                    <title>%s</title>
                  </head>
                  <body style="margin:0;background:#f5f7fb;color:#162033;font-family:Arial,Helvetica,sans-serif;">
                    <table role="presentation" width="100%%" cellspacing="0" cellpadding="0" style="background:#f5f7fb;padding:32px 16px;">
                      <tr>
                        <td align="center">
                          <table role="presentation" width="100%%" cellspacing="0" cellpadding="0" style="max-width:560px;background:#ffffff;border:1px solid #e6ebf2;border-radius:18px;overflow:hidden;box-shadow:0 18px 45px rgba(22,32,51,0.08);">
                            <tr>
                              <td style="background:#123c69;padding:28px 32px;color:#ffffff;">
                                <div style="font-size:13px;letter-spacing:.08em;text-transform:uppercase;font-weight:700;color:#bde0fe;">%s</div>
                                <div style="font-size:28px;line-height:1.2;font-weight:800;margin-top:8px;">EDIFY</div>
                              </td>
                            </tr>
                            <tr>
                              <td style="padding:34px 32px 10px;">
                                <h1 style="margin:0;color:#162033;font-size:26px;line-height:1.25;">%s</h1>
                                <p style="margin:14px 0 0;color:#53627a;font-size:16px;line-height:1.65;">%s</p>
                              </td>
                            </tr>
                            <tr>
                              <td align="center" style="padding:22px 32px 18px;">
                                <a href="%s" style="display:inline-block;background:#f97316;color:#ffffff;text-decoration:none;font-weight:800;font-size:16px;padding:14px 24px;border-radius:12px;">%s</a>
                              </td>
                            </tr>
                            <tr>
                              <td style="background:#f9fbfd;border-top:1px solid #edf1f7;padding:20px 32px;">
                                <p style="margin:0;color:#6b7688;font-size:13px;line-height:1.6;">%s</p>
                              </td>
                            </tr>
                          </table>
                        </td>
                      </tr>
                    </table>
                  </body>
                </html>
                """.formatted(
                escapeHtml(title),
                escapeHtml(eyebrow),
                escapeHtml(title),
                escapeHtml(intro),
                escapeHtml(actionUrl),
                escapeHtml(actionLabel),
                escapeHtml(note));
    }

    private static String escapeHtml(String value) {
        return value
                .replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;");
    }
}
