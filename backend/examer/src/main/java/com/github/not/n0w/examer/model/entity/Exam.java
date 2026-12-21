package com.github.not.n0w.examer.model.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.ManyToOne;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.DynamicUpdate;
import org.hibernate.annotations.Generated;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;

@Getter
@Setter
@Entity
@DynamicUpdate
public class Exam extends CreatedEntity {
    @Column(nullable = false, length = 200)
    private String title;

    @Column(columnDefinition = "text")
    private String description;

    @Column(nullable = false)
    private LocalDate examDate;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Stage stage = Stage.FILLING;

    @Generated
    @Column(nullable = false, unique = true, length = 32, updatable = false)
    @Setter(AccessLevel.NONE)
    private String inviteCode;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private User owner;

    public Instant deadline() {
        return examDate.atTime(22, 0).atZone(ZoneId.of(owner.getTimezone())).toInstant();
    }

    public boolean canStudyAt(Instant now) {
        return stage == Stage.STUDYING && now.isBefore(deadline());
    }

    public enum Stage {
        FILLING, STUDYING, FINISHED
    }
}
