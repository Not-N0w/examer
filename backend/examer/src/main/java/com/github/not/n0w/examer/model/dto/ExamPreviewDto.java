package com.github.not.n0w.examer.model.dto;

import com.github.not.n0w.examer.model.entity.Exam;
import lombok.Data;

import java.time.LocalDate;

@Data
public class ExamPreviewDto {
    private String title;
    private LocalDate examDate;
    private Exam.Stage stage;
}
