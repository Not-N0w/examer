package com.github.not.n0w.examer.model.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record CardProgressDto(Long cardId, Long userId, BigDecimal coef, LocalDate nextReview) {}
