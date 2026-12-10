package com.example.tts_in_spring.tournament_contact;

import org.mapstruct.Mapper;

import com.example.tts_in_spring.tournament_contact.dto.*;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

@Mapper(componentModel = "spring")
public interface TournamentContactMapper {
    TournamentContactResponse toResponse(TournamentContact tournamentContact);

    TournamentContactResponseLite toResponseLite(TournamentContact tournamentContact);

    @Mapping(target = "id", ignore = true)
    TournamentContact toEntity(TournamentContactRequest tournamentContactRequest);

    void updateEntity(TournamentContactUpdateRequest tournamentContactUpdateRequest, @MappingTarget TournamentContact tournamentContact);
}
