package com.github.not.n0w.examer.model.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.ManyToOne;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
public class Card extends CreatedEntity {
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Exam exam;

    @ManyToOne(fetch = FetchType.LAZY)
    private User author;

    @Column(nullable = false, columnDefinition = "text")
    private String question;

    @Column(columnDefinition = "text")
    private String answer;

    @Column(name = "is_fixed", nullable = false)
    private boolean fixed;

    @Column(nullable = false)
    private short minutesToLearn = 10;
}
