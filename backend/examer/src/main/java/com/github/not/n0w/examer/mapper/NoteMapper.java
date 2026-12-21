package com.github.not.n0w.examer.mapper;

import com.github.not.n0w.examer.model.dto.NoteDto;
import com.github.not.n0w.examer.model.dto.NoteDto.NoteInput;
import com.github.not.n0w.examer.model.entity.Card;
import com.github.not.n0w.examer.model.entity.Note;
import com.github.not.n0w.examer.model.entity.User;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.List;

@Mapper(config = MappingConfig.class)
public interface NoteMapper {
    @Mapping(target = "cardId", source = "card.id")
    @Mapping(target = "userId", source = "user.id")
    NoteDto toDto(Note note);
    List<NoteDto> toDtos(List<Note> notes);

    @Mapping(target = "status", ignore = true)
    Note toEntity(NoteInput dto, Card card, User user);
}
