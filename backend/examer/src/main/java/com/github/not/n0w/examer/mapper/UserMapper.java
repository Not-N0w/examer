package com.github.not.n0w.examer.mapper;

import com.github.not.n0w.examer.model.dto.RegisterRequest;
import com.github.not.n0w.examer.model.dto.UserDto;
import com.github.not.n0w.examer.model.entity.User;
import org.mapstruct.BeanMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(config = MappingConfig.class)
public interface UserMapper {
    @Mapping(target = "serverTime", expression = "java(user.now())")
    UserDto toDto(User user);

    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "login", source = "request.login")
    @Mapping(target = "email", source = "request.email")
    @Mapping(target = "remindersEnabled", source = "request.remindersEnabled")
    @Mapping(target = "timezone", source = "request.timezone")
    @Mapping(target = "passwordHash", source = "passwordHash")
    User toEntity(RegisterRequest request, String passwordHash);
}
