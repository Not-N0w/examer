package com.github.not.n0w.examer.mapper;

import com.github.not.n0w.examer.model.dto.CardProgressDto;
import com.github.not.n0w.examer.model.entity.CardProgress;
import com.github.not.n0w.examer.model.entity.CardProgressId;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(config = MappingConfig.class)
public interface CardProgressMapper {
    @Mapping(target = ".", source = "id")
    CardProgressDto toDto(CardProgressId id, CardProgress progress);
}
