package com.github.not.n0w.examer.mapper;

import com.github.not.n0w.examer.model.dto.CardAnswerDto;
import com.github.not.n0w.examer.model.dto.CardAnswerDto.Grade;
import com.github.not.n0w.examer.model.entity.Card;
import com.github.not.n0w.examer.model.entity.CardAnswer;
import com.github.not.n0w.examer.model.entity.User;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.List;

@Mapper(config = MappingConfig.class)
public interface CardAnswerMapper {
    @Mapping(target = "cardId", source = "card.id")
    @Mapping(target = "userId", source = "user.id")
    CardAnswerDto toDto(CardAnswer answer);
    List<CardAnswerDto> toDtos(List<CardAnswer> answers);

    CardAnswer toEntity(Grade dto, Card card, User user);
}
