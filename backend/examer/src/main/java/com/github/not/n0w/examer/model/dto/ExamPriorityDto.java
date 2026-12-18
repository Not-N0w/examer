package com.github.not.n0w.examer.model.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import lombok.Data;

@Data
public class ExamPriorityDto {
    @NotNull
    @Positive
    private Long examId;

    @NotNull
    @PositiveOrZero
    private Integer priority;
}
