package com.github.not.n0w.examer.mapper;

import com.github.not.n0w.examer.model.dto.CardDto.CardInput;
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

import java.util.List;

@Mapper(config = MappingConfig.class)
public interface CardMapper {
    @Mapping(target = "examId", source = "exam.id")
    @Mapping(target = "authorId", source = "author.id")
    CardDto toDto(Card card);
    List<CardDto> toDtos(List<Card> cards);

    @Mapping(target = "author", source = "member.user")
    @Mapping(target = "fixed", ignore = true)
    @Mapping(target = "answer", qualifiedByName = "normalizeAnswer")
    Card toEntity(CardInput dto, ExamMember member);

    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE,
                 unmappedTargetPolicy = ReportingPolicy.IGNORE)
    @Mapping(target = "answer", qualifiedByName = "normalizeAnswer")
    void updateEntity(CardInput dto, @MappingTarget Card card);

    @Named("normalizeAnswer")
    default String normalizeAnswer(String answer) {
        return StringUtils.hasText(answer) ? answer : null;
    }
}
