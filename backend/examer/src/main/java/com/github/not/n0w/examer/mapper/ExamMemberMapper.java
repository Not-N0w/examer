package com.github.not.n0w.examer.mapper;

import com.github.not.n0w.examer.model.dto.ExamMemberDto;
import com.github.not.n0w.examer.model.entity.ExamMember;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.List;

@Mapper(config = MappingConfig.class)
public interface ExamMemberMapper {
    @Mapping(target = ".", source = "id")
    @Mapping(target = "login", source = "user.login")
    @Mapping(target = "avatarObjectKey", source = "user.avatarObjectKey")
    ExamMemberDto toDto(ExamMember member);
    List<ExamMemberDto> toDtos(List<ExamMember> members);
}
