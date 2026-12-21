package com.github.not.n0w.examer.model.dto;

import com.github.not.n0w.examer.model.entity.Exam;

import java.time.LocalDate;

public record ExamStatsDto(Long examId, String title, LocalDate examDate, Exam.Stage stage,
                           long totalCards, long familiarCards, long newCards,
                           int progressPercent, int readinessPercent, boolean atRisk) {
    public ExamStatsDto finished() {
        return new ExamStatsDto(examId, title, examDate, Exam.Stage.FINISHED, totalCards, familiarCards,
                newCards, progressPercent, readinessPercent, false);
    }
}
