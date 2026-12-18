package com.github.not.n0w.examer.mapper;

import com.github.not.n0w.examer.model.dto.CardAnswerDto;
import com.github.not.n0w.examer.model.entity.Card;
import com.github.not.n0w.examer.model.entity.CardAnswer;
import com.github.not.n0w.examer.model.entity.User;
import org.mapstruct.BeanMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.List;

@Mapper(config = MappingConfig.class)
public interface CardAnswerMapper {
    @Mapping(target = "cardId", source = "card.id")
    @Mapping(target = "userId", source = "user.id")
    CardAnswerDto toDto(CardAnswer answer);
    List<CardAnswerDto> toDtos(List<CardAnswer> answers);

    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "card", source = "card")
    @Mapping(target = "user", source = "user")
    @Mapping(target = "grade", source = "dto.grade")
    CardAnswer toEntity(CardAnswerDto dto, Card card, User user);
}
