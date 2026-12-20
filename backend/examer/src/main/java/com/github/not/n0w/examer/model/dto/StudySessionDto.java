package com.github.not.n0w.examer.model.dto;

import com.github.not.n0w.examer.model.entity.StudySessionStep;

import java.time.LocalDate;

public record StudySessionDto(Long planItemId, Long examId, LocalDate day, int reviewCards, int newCards,
                              int totalSteps, Long stepId, Integer stepNumber, StudySessionStep.Phase phase,
                              CardDto card, boolean done) {}
