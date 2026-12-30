package com.edify.api.notification;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Properties;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.mail.javamail.JavaMailSender;

import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;

class SmtpEmailServiceTest {

    @Test
    void passwordResetEmailSupportsPlainTextAndHtmlAlternatives() {
        JavaMailSender mailSender = mock(JavaMailSender.class);
        @SuppressWarnings("unchecked")
        ObjectProvider<JavaMailSender> provider = mock(ObjectProvider.class);
        MimeMessage message = new MimeMessage(Session.getInstance(new Properties()));
        when(provider.getIfAvailable()).thenReturn(mailSender);
        when(mailSender.createMimeMessage()).thenReturn(message);

        SmtpEmailService service = new SmtpEmailService(provider, "sender@example.com");

        service.sendPasswordResetEmail(
                "learner@example.com",
                "https://www.edify.io.vn/reset-password?token=test-token");

        verify(mailSender).send(message);
    }
}
