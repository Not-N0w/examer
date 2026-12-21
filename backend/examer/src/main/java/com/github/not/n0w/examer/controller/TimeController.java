package com.github.not.n0w.examer.controller;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.github.not.n0w.examer.service.StudyReminders;
import com.github.not.n0w.examer.service.StudyTimeService;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Set;

@RestController
@RequestMapping("/api/time")
@RequiredArgsConstructor
@SecurityRequirements
public class TimeController {
    private final StudyTimeService time;
    private final StudyReminders reminders;

    @Value("${TIME_SECRET:}")
    private String secret;

    public record Advance(String secret, @NotBlank String exam, @NotEmpty Set<@NotBlank String> users,
                          @JsonProperty("new_time") @NotNull LocalDateTime newTime) {}
    public record Reset(String secret) {}
    public record Result(int users, int sent, int failed) {}

    @PostMapping("/advance")
    public Result advance(@Valid @RequestBody Advance request) {
        checkSecret(request.secret());
        var target = request.newTime().atZone(ZoneId.of("Europe/Moscow")).toInstant();
        var pending = time.advance(request.exam(), request.users(), target);
        int sent = 0;
        int failed = 0;
        for (var reminder : pending) {
            switch (reminders.send(reminder)) {
                case SENT -> sent++;
                case FAILED -> failed++;
            }
        }
        return new Result(request.users().size(), sent, failed);
    }

    @PostMapping("/reset")
    public Result reset(@RequestBody Reset request) {
        checkSecret(request.secret());
        return new Result(time.reset(), 0, 0);
    }

    private void checkSecret(String supplied) {
        if (secret.isBlank() || supplied == null || !MessageDigest.isEqual(
                secret.getBytes(StandardCharsets.UTF_8), supplied.getBytes(StandardCharsets.UTF_8))) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
    }
}
