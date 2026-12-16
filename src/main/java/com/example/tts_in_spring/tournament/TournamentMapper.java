package com.example.tts_in_spring.tournament;

import com.example.tts_in_spring.category.CategoryMapper;
import com.example.tts_in_spring.tournament.dto.*;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.Named;

@Mapper(componentModel = "spring", uses = {CategoryMapper.class})
public interface TournamentMapper {
    @Mapping(target = "code", ignore = true)
    TournamentResponse toResponse(Tournament tournament);

    @Named("toHostResponse")
    TournamentResponse toHostResponse(Tournament tournament);

    TournamentResponseLite toResponseLite(Tournament tournament);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "stage", ignore = true)
    @Mapping(target = "categories", ignore = true)
    Tournament toEntity(TournamentRequest tournamentRequest);

    void updateNameEntity(TournamentNameUpdateRequest request, @MappingTarget Tournament tournament);
}
