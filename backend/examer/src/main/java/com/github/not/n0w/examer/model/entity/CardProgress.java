package com.github.not.n0w.examer.model.entity;

import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.MapsId;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;

@Getter
@Setter
@Entity
public class CardProgress {
    @EmbeddedId
    @Setter(AccessLevel.NONE)
    private CardProgressId id;

    @MapsId("userId")
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @MapsId("cardId")
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "card_id", nullable = false)
    private Card card;

    @Column(nullable = false, precision = 4, scale = 3)
    private BigDecimal coef = BigDecimal.ZERO;

    private LocalDate nextReview;

    public void recordGrade(BigDecimal grade, LocalDate today) {
        coef = nextReview == null && coef.signum() == 0 ? grade : average(coef, grade);
        nextReview = today.plusDays(reviewInterval(coef.doubleValue()));
    }

    public static BigDecimal average(BigDecimal previous, BigDecimal grade) {
        return previous.add(grade).divide(BigDecimal.TWO, 3, RoundingMode.HALF_UP);
    }

    public static int reviewInterval(double coefficient) {
        return switch (coefficient) {
            case double v when v < 0.5 -> 1;
            case double v when v < 0.75 -> 2;
            case double v when v < 0.9 -> 4;
            default -> 7;
        };
    }
}
