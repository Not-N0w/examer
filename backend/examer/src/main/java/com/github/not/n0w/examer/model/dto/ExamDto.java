package com.github.not.n0w.examer.model.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.github.not.n0w.examer.model.entity.Exam;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.time.LocalDate;

import static com.fasterxml.jackson.annotation.JsonProperty.Access.READ_ONLY;

@Data
@NoArgsConstructor
public class ExamDto {
    @JsonProperty(access = READ_ONLY)
    private Long id;

    @NotBlank(message = "Title is required")
    @Size(max = 200, message = "Title is too long")
    private String title;

    private String description;

    @NotNull(message = "Exam date is required")
    private LocalDate examDate;

    @JsonProperty(access = READ_ONLY)
    private Exam.Stage stage;

    @JsonProperty(access = READ_ONLY)
    private String inviteCode;

    @JsonProperty(access = READ_ONLY)
    private Long ownerId;

    @JsonProperty(access = READ_ONLY)
    private Instant createdAt;
}
