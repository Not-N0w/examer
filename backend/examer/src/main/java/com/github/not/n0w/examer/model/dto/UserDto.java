package com.github.not.n0w.examer.model.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.Data;

import java.security.Principal;
import java.time.Instant;

@Data
public class UserDto implements Principal {
    private Long id;
    private String login;
    private String email;
    private boolean emailVerified;
    private boolean remindersEnabled;
    private String timezone;
    private String avatarObjectKey;
    private Instant createdAt;
    private Instant serverTime;
    private long timeOffsetMs;

    @Override
    @JsonIgnore
    public String getName() {
        return login;
    }
}
