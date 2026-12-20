package com.github.not.n0w.examer.model;

import com.github.not.n0w.examer.model.dto.UserDto;
import lombok.Getter;

import java.util.List;

@Getter
public class UserPrincipal extends org.springframework.security.core.userdetails.User {
    private final UserDto user;

    public UserPrincipal(UserDto user, String passwordHash) {
        super(user.getLogin(), passwordHash, List.of());
        this.user = user;
    }
}
