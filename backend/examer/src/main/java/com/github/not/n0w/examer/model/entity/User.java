package com.github.not.n0w.examer.model.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.DynamicUpdate;

import java.time.Instant;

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

    @Column(name = "email_verified", nullable = false)
    private boolean emailVerified;

    @Column(name = "reminders_enabled", nullable = false)
    private boolean remindersEnabled;

    @JsonIgnore
    @Column(name = "password_hash", nullable = false)
    private String passwordHash;

    @Column(nullable = false, length = 64)
    private String timezone = "Europe/Moscow";

    @Column(name = "time_offset_ms", nullable = false)
    private long timeOffsetMs;

    public Instant now() {
        return Instant.now().plusMillis(timeOffsetMs);
    }

    @Column(name = "manual_priorities", nullable = false)
    private boolean manualPriorities;

    @Column(name = "avatar_object_key")
    private String avatarObjectKey;
}
