package com.github.not.n0w.examer.model.dto;

import com.github.not.n0w.examer.model.entity.StudySessionStep;
import lombok.Data;

import java.time.LocalDate;

@Data
public class StudySessionDto {
    private Long planItemId;
    private Long examId;
    private LocalDate day;
    private int reviewCards;
    private int newCards;
    private int totalSteps;
    private Long stepId;
    private Integer stepNumber;
    private StudySessionStep.Phase phase;
    private CardDto card;
    private boolean done;
}
