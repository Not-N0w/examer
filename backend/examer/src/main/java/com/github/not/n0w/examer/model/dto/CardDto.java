package com.github.not.n0w.examer.model.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.Positive;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

import static com.fasterxml.jackson.annotation.JsonProperty.Access.READ_ONLY;

@Data
@NoArgsConstructor
public class CardDto {
    @JsonProperty(access = READ_ONLY)
    private Long id;

    @JsonProperty(access = READ_ONLY)
    private Long examId;

    @JsonProperty(access = READ_ONLY)
    private Long authorId;

    private String question;
    private String answer;

    @Positive(message = "Learning time must be positive")
    private Short minutesToLearn;

    @JsonProperty(access = READ_ONLY)
    private boolean fixed;

    @JsonProperty(access = READ_ONLY)
    private Instant createdAt;
}
