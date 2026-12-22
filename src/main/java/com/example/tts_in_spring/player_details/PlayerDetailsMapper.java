package com.example.tts_in_spring.player_details;

import com.example.tts_in_spring.player_details.dto.*;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

@Mapper(componentModel = "spring")
public interface PlayerDetailsMapper {
    PlayerDetailsResponse toResponse(PlayerDetails playerDetails);

    PlayerDetailsResponseLite toResponseLite(PlayerDetails playerDetails);

    PlayerDetailsHostResponse toHostResponse(PlayerDetails playerDetails);

    @Mapping(target = "id", ignore = true)
    PlayerDetails toEntity(PlayerDetailsRequest playerDetailsRequest);

    void updateRankEntity(PlayerDetailsUpdateRankRequest request, @MappingTarget PlayerDetails playerDetails);

    void updateSeededEntity(PlayerDetailsUpdateSeededRequest request, @MappingTarget PlayerDetails playerDetails);
}
