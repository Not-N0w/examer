package com.github.not.n0w.examer.model.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.ManyToOne;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.Generated;

import java.math.BigDecimal;
import java.time.Instant;

@Getter
@Setter
@Entity
public class CardAnswer extends BaseEntity {
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Card card;

    @Column(nullable = false, precision = 3, scale = 2)
    private BigDecimal grade;

    @Generated
    @Column(nullable = false, updatable = false)
    @Setter(AccessLevel.NONE)
    private Instant answeredAt;
}
