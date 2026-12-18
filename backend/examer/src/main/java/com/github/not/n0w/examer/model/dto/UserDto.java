package com.github.not.n0w.examer.model.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.security.Principal;
import java.time.Instant;

@Data
@NoArgsConstructor
public class UserDto implements Principal {
    private Long id;
    private String login;
    private String email;
    private String timezone;
    private String avatarObjectKey;
    private Instant createdAt;

    @Override
    @JsonIgnore
    public String getName() {
        return login;
    }
}
