package com.github.not.n0w.examer.mapper;

import com.github.not.n0w.examer.model.dto.StudySessionDto;
import com.github.not.n0w.examer.model.entity.PlanItem;
import com.github.not.n0w.examer.model.entity.StudySessionStep;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(config = MappingConfig.class, uses = CardMapper.class)
public interface StudySessionMapper {
    @Mapping(target = "planItemId", source = "item.id")
    @Mapping(target = "examId", source = "item.exam.id")
    @Mapping(target = "day", source = "item.studyDay.day")
    @Mapping(target = "totalSteps", expression = "java(2 * item.cardCount())")
    @Mapping(target = "stepId", source = "step.id")
    StudySessionDto toDto(PlanItem item, StudySessionStep step);
}
