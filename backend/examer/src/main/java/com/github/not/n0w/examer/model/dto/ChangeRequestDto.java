package com.github.not.n0w.examer.model.dto;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.github.not.n0w.examer.model.entity.ChangeRequest;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Positive;
import lombok.Data;

import java.time.Instant;

import static com.fasterxml.jackson.annotation.JsonProperty.Access.READ_ONLY;

@Data
public class ChangeRequestDto {
    @JsonProperty(access = READ_ONLY)
    private Long id;

    @JsonProperty(access = READ_ONLY)
    private Long cardId;

    @JsonProperty(access = READ_ONLY)
    private Long authorId;

    @JsonProperty(access = READ_ONLY)
    private Long moderatorId;

    @JsonAlias("note_id")
    @Positive(message = "Invalid note ID")
    private Long noteId;

    @JsonProperty(access = READ_ONLY)
    private String originalAnswer;

    private String newAnswer;

    @JsonProperty(access = READ_ONLY)
    private ChangeRequest.Status status;

    @JsonProperty(access = READ_ONLY)
    private Instant createdAt;

    @JsonProperty(access = READ_ONLY)
    private Instant reviewedAt;

    @JsonIgnore
    @AssertTrue(message = "Provide either newAnswer or noteId")
    public boolean isProposalValid() {
        return noteId == null ? newAnswer != null && !newAnswer.isBlank() : newAnswer == null;
    }
}
