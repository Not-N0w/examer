package com.github.not.n0w.examer.service;

import com.github.not.n0w.examer.model.dto.ExamDto;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

public interface ExamService {
    ExamDto createExam(@NotNull @Valid ExamDto dto);
    ExamDto nextStage(@NotNull Long examId);
}
