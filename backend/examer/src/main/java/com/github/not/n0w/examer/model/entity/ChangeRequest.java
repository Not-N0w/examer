package com.github.not.n0w.examer.model.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToOne;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;

@Getter
@Setter
@Entity
public class ChangeRequest extends CreatedEntity {
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Card card;

    @ManyToOne(fetch = FetchType.LAZY)
    private User author;

    @ManyToOne(fetch = FetchType.LAZY)
    private User moderator;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "note_id", unique = true)
    private Note note;

    @Column(columnDefinition = "text")
    private String originalAnswer;

    @Column(nullable = false, columnDefinition = "text")
    private String newAnswer;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Status status = Status.PENDING;

    private Instant reviewedAt;

    public enum Status {
        PENDING, ACCEPTED, REJECTED
    }
}
