package com.github.not.n0w.examer.mapper;

import com.github.not.n0w.examer.model.dto.RegisterRequest;
import com.github.not.n0w.examer.model.dto.UserDto;
import com.github.not.n0w.examer.model.entity.User;
import org.mapstruct.BeanMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

@Mapper(config = MappingConfig.class)
public interface UserMapper {
    @Mapping(target = "serverTime", expression = "java(user.now())")
    UserDto toDto(User user);

    @BeanMapping(unmappedTargetPolicy = ReportingPolicy.IGNORE)
    User toEntity(RegisterRequest request, String passwordHash);
}
