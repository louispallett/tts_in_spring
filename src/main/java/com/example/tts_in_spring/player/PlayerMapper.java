package com.example.tts_in_spring.player;

import com.example.tts_in_spring.category.CategoryLiteMapper;
import com.example.tts_in_spring.player.dto.*;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

@Mapper(componentModel = "spring", uses = {CategoryLiteMapper.class})
public interface PlayerMapper {
    PlayerResponse toResponse(Player player);

    PlayerCategoryResponse toCategoryResponse(Player player);

    PlayerHostResponse toHostResponse(Player player);

    @Mapping(target = "teamId", source = "team.id")
    PlayerResponseLite toResponseLite(Player player);

    @Mapping(target = "teamId", source = "team.id")
    PlayerHostResponseLite toHostResponseLite(Player player);

    @Mapping(target = "id", ignore = true)
    Player toEntity(PlayerRequest playerRequest);

    void updateTeamEntity(AddTeamRequest request, @MappingTarget Player player);
}
