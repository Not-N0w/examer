package com.github.not.n0w.examer.model.dto;

import jakarta.validation.constraints.Positive;

import java.time.Instant;

public record CardDto(Long id, Long examId, Long authorId, String question, String answer,
                      short minutesToLearn, boolean fixed, Instant createdAt) {
    public record CardInput(String question, String answer, @Positive Short minutesToLearn) {}
}
