package com.github.not.n0w.examer.mapper;

import com.github.not.n0w.examer.model.dto.NoteDto;
import com.github.not.n0w.examer.model.entity.Card;
import com.github.not.n0w.examer.model.entity.Note;
import com.github.not.n0w.examer.model.entity.User;
import org.mapstruct.BeanMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface NoteMapper {
    @Mapping(target = "cardId", source = "card.id")
    @Mapping(target = "userId", source = "user.id")
    NoteDto toDto(Note note);

    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "card", source = "card")
    @Mapping(target = "user", source = "user")
    @Mapping(target = "text", source = "dto.text")
    Note toEntity(NoteDto dto, Card card, User user);
}
