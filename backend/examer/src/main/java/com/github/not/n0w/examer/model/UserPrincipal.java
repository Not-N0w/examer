package com.github.not.n0w.examer.model;

import com.github.not.n0w.examer.model.dto.UserDto;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.List;

@Data
@EqualsAndHashCode(callSuper = true)
public class UserPrincipal extends org.springframework.security.core.userdetails.User {
    private final UserDto user;

    public UserPrincipal(UserDto user, String passwordHash) {
        super(user.getLogin(), passwordHash, List.of());
        this.user = user;
    }
}
