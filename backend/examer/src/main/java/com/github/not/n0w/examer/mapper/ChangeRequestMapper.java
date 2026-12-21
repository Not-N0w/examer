package com.github.not.n0w.examer.mapper;

import com.github.not.n0w.examer.model.dto.ChangeRequestDto;
import com.github.not.n0w.examer.model.dto.ChangeRequestDto.Proposal;
import com.github.not.n0w.examer.model.entity.Card;
import com.github.not.n0w.examer.model.entity.ChangeRequest;
import com.github.not.n0w.examer.model.entity.User;
import org.mapstruct.BeanMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

import java.util.List;

@Mapper(config = MappingConfig.class)
public interface ChangeRequestMapper {
    @Mapping(target = "cardId", source = "card.id")
    @Mapping(target = "authorId", source = "author.id")
    @Mapping(target = "moderatorId", source = "moderator.id")
    @Mapping(target = "noteId", source = "note.id")
    ChangeRequestDto toDto(ChangeRequest request);
    List<ChangeRequestDto> toDtos(List<ChangeRequest> requests);

    @Mapping(target = "author", source = "author")
    @BeanMapping(unmappedTargetPolicy = ReportingPolicy.IGNORE)
    ChangeRequest toEntity(Proposal dto, Card card, User author);
}
