package com.github.not.n0w.examer.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.NestedExceptionUtils;
import org.springframework.http.HttpStatus;
import org.springframework.mail.MailException;
import org.springframework.mail.MailSendException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.regex.Pattern;

@Slf4j
@Service
public class MailService {
    private static final Pattern SMTP_STATUS =
            Pattern.compile("(?m)^[45][0-9]{2}\\b(?:[ -][45]\\.[0-9]{1,3}\\.[0-9]{1,3})?");
    private final JavaMailSender sender;
    private final String from;
    private final boolean configured;

    public MailService(JavaMailSender sender, @Value("${spring.mail.username}") String username,
                       @Value("${spring.mail.password}") String password) {
        this.sender = sender;
        this.from = username;
        this.configured = !username.isBlank() && !password.isBlank();
        if (!configured) {
            log.warn("SMTP not configured: username present={}, password present={}",
                    !username.isBlank(), !password.isBlank());
        }
    }

    public boolean isConfigured() {
        return configured;
    }

    public void send(String email, String subject, String text) {
        if (!configured) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Mail is not configured");
        }
        var message = new SimpleMailMessage();
        message.setFrom(from);
        message.setTo(email);
        message.setSubject(subject);
        message.setText(text);
        try {
            sender.send(message);
        } catch (MailException e) {
            Throwable failure = e;
            if (e instanceof MailSendException send && !send.getFailedMessages().isEmpty()) {
                failure = send.getMessageExceptions()[0];
            }
            Throwable cause = NestedExceptionUtils.getMostSpecificCause(failure);
            var status = SMTP_STATUS.matcher(String.valueOf(cause.getMessage()));
            log.warn("SMTP send failed: error={}, cause={}, status={}", e.getClass().getSimpleName(),
                    cause.getClass().getSimpleName(), status.find() ? status.group() : "unknown");
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Could not send email", e);
        }
    }
}
