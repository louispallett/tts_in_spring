package com.example.tts_in_spring.player;

import com.example.tts_in_spring.category.CategoryLiteMapperImpl;
import com.example.tts_in_spring.match.MatchMapperImpl;
import com.example.tts_in_spring.participant.ParticipantMapperImpl;
import com.example.tts_in_spring.player.dto.PlayerResponse;
import com.example.tts_in_spring.team.TeamMapperImpl;
import com.example.tts_in_spring.team.TeamTestBuilder;
import com.example.tts_in_spring.team.Team;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.junit.jupiter.SpringExtension;
import static org.assertj.core.api.Assertions.assertThat;

@ExtendWith(SpringExtension.class)
@Import({
        PlayerMapperImpl.class,
        TeamMapperImpl.class,
        MatchMapperImpl.class,
        ParticipantMapperImpl.class,
        CategoryLiteMapperImpl.class
})
public class PlayerMappingIntegrationTest {
    @Autowired
    private PlayerMapper playerMapper;

    @Test
    void toResponse_mapsAllScalarFields() {
        PlayerResponse response = playerMapper.toResponse(PlayerTestBuilder.aPlayer().build());

        assertThat(response.id()).isEqualTo(1000L);
        assertThat(response.playerDetails().male()).isTrue();
        assertThat(response.playerDetails().user()).isNotNull();
        assertThat(response.playerDetails().user().id()).isEqualTo(2L);
        assertThat(response.category()).isNotNull();
        assertThat(response.category().id()).isEqualTo(100L);
        assertThat(response.team()).isNull();
    }

    @Test
    void toResponse_mapsTeamField() {
        Team team = TeamTestBuilder.aTeam().build();
        PlayerResponse response = playerMapper.toResponse(PlayerTestBuilder.aPlayer().withTeam(team).build());

        assertThat(response.team()).isNotNull();
        assertThat(response.team().id()).isEqualTo(10000L);
    }
}
