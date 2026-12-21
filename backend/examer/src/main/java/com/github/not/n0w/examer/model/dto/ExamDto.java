package com.github.not.n0w.examer.model.dto;

import com.github.not.n0w.examer.model.entity.Exam;
import com.github.not.n0w.examer.model.entity.ExamMember;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.time.LocalDate;

public record ExamDto(Long id, String title, String description, LocalDate examDate, Instant deadline,
                      Exam.Stage stage, String inviteCode, Long ownerId, ExamMember.Role role, Integer priority,
                      boolean atRisk, boolean examToday, Instant createdAt) {
    public record ExamInput(@NotBlank @Size(max = 200) String title, String description, @NotNull LocalDate examDate) {
        public ExamInput {
            if (title != null) title = title.strip();
        }
    }
}
