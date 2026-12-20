package com.github.not.n0w.examer.model.dto;

import com.github.not.n0w.examer.model.entity.Exam;

import java.time.LocalDate;

public record ExamPreviewDto(String title, LocalDate examDate, Exam.Stage stage) {}
