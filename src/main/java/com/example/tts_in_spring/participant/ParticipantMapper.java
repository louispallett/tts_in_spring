package com.example.tts_in_spring.participant;

import com.example.tts_in_spring.participant.dto.*;
import com.example.tts_in_spring.player.Player;
import com.example.tts_in_spring.player.dto.PlayerResponseLite;
import org.mapstruct.*;

@Mapper(componentModel = "spring")
public interface ParticipantMapper {
    @Mapping(target = "name", expression = "java(getParticipantName(participant))")
    @Mapping(target = "player", qualifiedByName = "participantPlayer")
    ParticipantResponse toResponse(Participant participant);

    @Mapping(target = "name", expression = "java(getParticipantName(participant))")
    ParticipantResponseLite toResponseLite(Participant participant);

    // Declared here rather than via uses = PlayerMapper.class, which would make the two mappers depend on each other
    // (PlayerMapper uses this one) and stop the app starting. @Named so mappers using both (e.g. TeamMapper) don't
    // find two candidates for Player -> PlayerResponseLite.
    @Named("participantPlayer")
    @Mapping(target = "teamId", source = "team.id")
    PlayerResponseLite toPlayerResponseLite(Player player);

    default String getParticipantName(Participant participant) {
        if (participant.getPlayer() != null) {
            return participant.getPlayer().getPlayerDetails().getUser().getFullName();
        }

        if (participant.getTeam() != null) {
            var players = participant.getTeam().getPlayers();

            return players.getFirst().getPlayerDetails().getUser().getFullName()
                    + " and "
                    + players.getLast().getPlayerDetails().getUser().getFullName();
        }

        return null;
    }

    @Mapping(target = "id", ignore = true)
    Participant toEntity(ParticipantRequest participantRequest);

    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    void submitScore(ParticipantSubmitScoreRequest request, @MappingTarget Participant participant);

    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    void updateResultText(UpdateResultTextRequest request, @MappingTarget Participant participant);

    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    void updateWinner(ParticipantUpdateWinnerRequest request, @MappingTarget Participant participant);
}
