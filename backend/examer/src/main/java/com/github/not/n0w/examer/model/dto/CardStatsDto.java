package com.github.not.n0w.examer.model.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
@AllArgsConstructor
public class CardStatsDto {
    private Long cardId;
    private String question;
    private long answerCount;
    private Double averageGrade;
    private BigDecimal coef;
    private LocalDate nextReview;
}
