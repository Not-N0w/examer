package com.github.not.n0w.examer.mapper;

import com.github.not.n0w.examer.model.dto.CardDto;
import com.github.not.n0w.examer.model.entity.Card;
import com.github.not.n0w.examer.model.entity.ExamMember;
import org.mapstruct.BeanMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.Named;
import org.mapstruct.NullValuePropertyMappingStrategy;
import org.mapstruct.ReportingPolicy;
import org.springframework.util.StringUtils;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface CardMapper {
    @Mapping(target = "examId", source = "exam.id")
    @Mapping(target = "authorId", source = "author.id")
    CardDto toDto(Card card);

    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "exam", source = "member.exam")
    @Mapping(target = "author", source = "member.user")
    @Mapping(target = "question", source = "dto.question")
    @Mapping(target = "answer", source = "dto.answer", qualifiedByName = "normalizeAnswer")
    @Mapping(target = "minutesToLearn", source = "dto.minutesToLearn")
    Card toEntity(CardDto dto, ExamMember member);

    @BeanMapping(ignoreByDefault = true, nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    @Mapping(target = "question", source = "question")
    @Mapping(target = "answer", source = "answer", qualifiedByName = "normalizeAnswer")
    @Mapping(target = "minutesToLearn", source = "minutesToLearn")
    void updateEntity(CardDto dto, @MappingTarget Card card);

    @Named("normalizeAnswer")
    default String normalizeAnswer(String answer) {
        return StringUtils.hasText(answer) ? answer : null;
    }
}
