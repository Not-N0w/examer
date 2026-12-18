package com.github.not.n0w.examer.mapper;

import com.github.not.n0w.examer.model.dto.ExamDto;
import com.github.not.n0w.examer.model.entity.Exam;
import com.github.not.n0w.examer.model.entity.User;
import org.mapstruct.BeanMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface ExamMapper {
    @Mapping(target = "ownerId", source = "owner.id")
    ExamDto toDto(Exam exam);

    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "title", source = "dto.title")
    @Mapping(target = "description", source = "dto.description")
    @Mapping(target = "examDate", source = "dto.examDate")
    @Mapping(target = "owner", source = "owner")
    Exam toEntity(ExamDto dto, User owner);
}
