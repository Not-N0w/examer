package com.github.not.n0w.examer.mapper;

import com.github.not.n0w.examer.model.dto.ExamDto;
import com.github.not.n0w.examer.model.dto.ExamPreviewDto;
import com.github.not.n0w.examer.model.entity.Exam;
import com.github.not.n0w.examer.model.entity.ExamMember;
import com.github.not.n0w.examer.model.entity.User;
import org.mapstruct.BeanMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.List;

@Mapper(config = MappingConfig.class)
public interface ExamMapper {
    @Mapping(target = "examToday", ignore = true)
    @Mapping(target = ".", source = "exam")
    @Mapping(target = "id", source = "exam.id")
    @Mapping(target = "stage", expression = "java(member.effectiveStage())")
    @Mapping(target = "deadline", expression = "java(member.getExam().deadline())")
    @Mapping(target = "ownerId", source = "exam.owner.id")
    ExamDto toDto(ExamMember member);
    List<ExamDto> toDtos(List<ExamMember> members);

    ExamPreviewDto toPreviewDto(Exam exam);

    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "title", source = "dto.title")
    @Mapping(target = "description", source = "dto.description")
    @Mapping(target = "examDate", source = "dto.examDate")
    @Mapping(target = "owner", source = "owner")
    Exam toEntity(ExamDto dto, User owner);
}
