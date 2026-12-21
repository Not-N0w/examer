package com.github.not.n0w.examer.model.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.DynamicUpdate;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;

@Getter
@Setter
@Entity
@DynamicUpdate
@Table(name = "users")
public class User extends CreatedEntity {
    @Column(nullable = false, unique = true, length = 50)
    private String login;

    @Column(nullable = false, unique = true)
    private String email;

    @Column(nullable = false)
    private boolean emailVerified;

    @Column(nullable = false)
    private boolean remindersEnabled;

    @JsonIgnore
    @Column(nullable = false)
    private String passwordHash;

    @Column(nullable = false, length = 64)
    private String timezone = "Europe/Moscow";

    @Column(nullable = false)
    private long timeOffsetMs;

    @Column(nullable = false)
    private boolean manualPriorities;

    private String avatarObjectKey;

    public Instant now() {
        return Instant.now().plusMillis(timeOffsetMs);
    }

    public LocalDate today() {
        return now().atZone(ZoneId.of(timezone)).toLocalDate();
    }
}
