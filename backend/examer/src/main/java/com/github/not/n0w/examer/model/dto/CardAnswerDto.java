package com.github.not.n0w.examer.model.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.Instant;

public record CardAnswerDto(Long id, Long cardId, Long userId, BigDecimal grade, Instant answeredAt) {
    public record Grade(@NotNull @DecimalMin("0") @DecimalMax("1") @Digits(integer = 1, fraction = 2)
                        BigDecimal grade) {}
}
