package com.github.not.n0w.examer.mapper;

import com.github.not.n0w.examer.model.dto.ExamDto;
import com.github.not.n0w.examer.model.dto.ExamDto.ExamInput;
import com.github.not.n0w.examer.model.dto.ExamPreviewDto;
import com.github.not.n0w.examer.model.entity.Exam;
import com.github.not.n0w.examer.model.entity.ExamMember;
import com.github.not.n0w.examer.model.entity.User;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(config = MappingConfig.class)
public interface ExamMapper {
    @Mapping(target = ".", source = "member.exam")
    @Mapping(target = "id", source = "member.exam.id")
    @Mapping(target = "stage", expression = "java(member.effectiveStage())")
    @Mapping(target = "deadline", expression = "java(member.getExam().deadline())")
    @Mapping(target = "ownerId", source = "member.exam.owner.id")
    ExamDto toDto(ExamMember member, boolean examToday);

    ExamPreviewDto toPreviewDto(Exam exam);

    @Mapping(target = "stage", ignore = true)
    Exam toEntity(ExamInput dto, User owner);
}
