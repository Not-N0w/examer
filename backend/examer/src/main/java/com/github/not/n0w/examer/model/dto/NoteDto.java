package com.github.not.n0w.examer.model.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.github.not.n0w.examer.model.entity.Note;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.time.Instant;

import static com.fasterxml.jackson.annotation.JsonProperty.Access.READ_ONLY;

@Data
public class NoteDto {
    @JsonProperty(access = READ_ONLY)
    private Long id;

    @JsonProperty(access = READ_ONLY)
    private Long cardId;

    @JsonProperty(access = READ_ONLY)
    private Long userId;

    @NotBlank(message = "Note text is required")
    private String text;

    @JsonProperty(access = READ_ONLY)
    private Note.Status status;

    @JsonProperty(access = READ_ONLY)
    private Instant createdAt;
}
