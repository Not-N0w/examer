package com.github.not.n0w.examer.model.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.ManyToOne;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
public class StudySessionStep extends BaseEntity {
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private PlanItem planItem;

    @Column(nullable = false)
    private int stepNumber;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Phase phase;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Card card;

    public enum Phase {
        REVIEW, LEARN, MIXED
    }
}
