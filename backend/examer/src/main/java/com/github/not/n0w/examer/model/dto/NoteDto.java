package com.github.not.n0w.examer.model.dto;

import com.github.not.n0w.examer.model.entity.Note;
import jakarta.validation.constraints.NotBlank;

import java.time.Instant;

public record NoteDto(Long id, Long cardId, Long userId, String text, Note.Status status, Instant createdAt) {
    public record NoteInput(@NotBlank String text) {}
}
