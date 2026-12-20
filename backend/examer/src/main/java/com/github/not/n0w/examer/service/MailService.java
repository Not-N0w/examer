package com.github.not.n0w.examer.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class MailService {
    private final JavaMailSender sender;
    private final String from;
    private final boolean configured;

    public MailService(JavaMailSender sender, @Value("${spring.mail.username}") String username,
                       @Value("${spring.mail.password}") String password) {
        this.sender = sender;
        this.from = username;
        this.configured = !username.isBlank() && !password.isBlank();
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
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Could not send email", e);
        }
    }
}
