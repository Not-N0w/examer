package com.github.not.n0w.examer.model.dto;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
public class CardProgressDto {
    private Long cardId;
    private Long userId;
    private BigDecimal coef;
    private LocalDate nextReview;
}
