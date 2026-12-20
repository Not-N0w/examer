package com.github.not.n0w.examer.model.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;

public record ExamPriorityDto(@NotNull @Positive Long examId, @NotNull @PositiveOrZero Integer priority) {}
