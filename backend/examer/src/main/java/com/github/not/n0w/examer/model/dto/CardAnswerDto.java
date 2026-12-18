package com.github.not.n0w.examer.model.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;
import java.time.Instant;

import static com.fasterxml.jackson.annotation.JsonProperty.Access.READ_ONLY;

@Data
public class CardAnswerDto {
    @JsonProperty(access = READ_ONLY)
    private Long id;

    @JsonProperty(access = READ_ONLY)
    private Long cardId;

    @JsonProperty(access = READ_ONLY)
    private Long userId;

    @NotNull
    @DecimalMin("0")
    @DecimalMax("1")
    @Digits(integer = 1, fraction = 2)
    private BigDecimal grade;

    @JsonProperty(access = READ_ONLY)
    private Instant answeredAt;
}
