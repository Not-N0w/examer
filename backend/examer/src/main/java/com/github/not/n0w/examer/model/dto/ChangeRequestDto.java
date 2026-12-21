package com.github.not.n0w.examer.model.dto;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.github.not.n0w.examer.model.entity.ChangeRequest;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Positive;

import java.time.Instant;

public record ChangeRequestDto(Long id, Long cardId, Long authorId, Long moderatorId, Long noteId,
                               String originalAnswer, String newAnswer, ChangeRequest.Status status,
                               Instant createdAt, Instant reviewedAt) {
    public record Proposal(@JsonAlias("note_id") @Positive Long noteId, String newAnswer) {
        @JsonIgnore
        @AssertTrue(message = "Provide either newAnswer or noteId")
        public boolean isValid() {
            return noteId == null ? newAnswer != null && !newAnswer.isBlank() : newAnswer == null;
        }
    }
}
