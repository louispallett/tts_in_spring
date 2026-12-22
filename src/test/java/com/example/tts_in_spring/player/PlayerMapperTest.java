package com.example.tts_in_spring.player;

import com.example.tts_in_spring.category.Eligibility;
import com.example.tts_in_spring.category.CategoryLiteMapper;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.test.util.ReflectionTestUtils;
import com.example.tts_in_spring.player_details.dto.PlayerDetailsResponseLite;
import com.example.tts_in_spring.player_details.dto.PlayerDetailsResponse;
import com.example.tts_in_spring.player.dto.PlayerHostResponse;
import com.example.tts_in_spring.player.dto.PlayerHostResponseLite;
import com.example.tts_in_spring.player.dto.PlayerResponse;
import com.example.tts_in_spring.player.dto.PlayerResponseLite;
import com.example.tts_in_spring.team.Team;
import com.example.tts_in_spring.team.TeamTestBuilder;
import org.junit.jupiter.api.Test;

import java.lang.reflect.RecordComponent;
import java.util.Arrays;
import org.mapstruct.factory.Mappers;

import static org.assertj.core.api.Assertions.assertThat;

public class PlayerMapperTest {
    private final PlayerMapper playerMapper = Mappers.getMapper(PlayerMapper.class);

    // Mappers.getMapper doesn't inject the mappers this one uses, so the category mapping is wired in by hand.
    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(playerMapper, "categoryLiteMapper", Mappers.getMapper(CategoryLiteMapper.class));
    }

    @Test
    void toResponse_mapsAllFields() {
        PlayerResponse response = playerMapper.toResponse(PlayerTestBuilder.aPlayer().build());

        assertThat(response.id()).isEqualTo(1000L);
        assertThat(response.playerDetails().male()).isTrue();
        assertThat(response.playerDetails().user()).isNotNull();
        assertThat(response.playerDetails().user().id()).isEqualTo(2L);
        assertThat(response.category()).isNotNull();
        assertThat(response.category().id()).isEqualTo(100L);
        assertThat(response.category().name()).isEqualTo("Men's Singles");
        assertThat(response.category().eligibility()).isEqualTo(Eligibility.MALE);
        assertThat(response.team()).isNull();
    }

    @Test
    void toResponse_mapsTeamField() {
        PlayerResponse response = playerMapper.toResponse(
                PlayerTestBuilder.aPlayer().withTeam(
                        TeamTestBuilder.aTeam().build()
                ).build()
        );

        assertThat(response.team()).isNotNull();
        assertThat(response.team().id()).isEqualTo(10000L);
    }

    @Test
    void toResponseLite_mapsAllFields() {
        PlayerResponseLite response = playerMapper.toResponseLite(PlayerTestBuilder.aPlayer().build());

        assertThat(response.id()).isEqualTo(1000L);
        assertThat(response.playerDetails().male()).isTrue();
        assertThat(response.teamId()).isNull();
    }

    @Test
    void toResponseLite_withTeam_mapsTeamId() {
        Team team = TeamTestBuilder.aTeam().build();

        PlayerResponseLite response = playerMapper.toResponseLite(PlayerTestBuilder.aPlayer().withTeam(team).build());

        assertThat(response.teamId()).isEqualTo(10000L);
    }

    @Test
    void toHostResponse_mapsRankAndSeeded() {
        Player player = PlayerTestBuilder.aPlayer().build();
        player.getPlayerDetails().setSeeded(true);
        player.getPlayerDetails().setRank(3);

        PlayerHostResponse response = playerMapper.toHostResponse(player);

        assertThat(response.id()).isEqualTo(1000L);
        assertThat(response.playerDetails().seeded()).isTrue();
        assertThat(response.playerDetails().rank()).isEqualTo(3);
        assertThat(response.category().id()).isEqualTo(100L);
    }

    @Test
    void toHostResponseLite_mapsRankSeededAndTeamId() {
        Player player = PlayerTestBuilder.aPlayer().withTeam(TeamTestBuilder.aTeam().build()).build();
        player.getPlayerDetails().setSeeded(true);
        player.getPlayerDetails().setRank(3);

        PlayerHostResponseLite response = playerMapper.toHostResponseLite(player);

        assertThat(response.id()).isEqualTo(1000L);
        assertThat(response.playerDetails().seeded()).isTrue();
        assertThat(response.playerDetails().rank()).isEqualTo(3);
        assertThat(response.teamId()).isEqualTo(10000L);
    }

    // Rank and seeding are host-only. These DTOs reach players and observers, so they must never carry them. Since
    // they moved to PlayerDetails, that includes the PlayerDetails DTOs nested in the public player responses.
    @Test
    void nonHostPlayerResponses_haveNoRankOrSeeded() {
        for (Class<?> dto : new Class<?>[]{
                PlayerResponse.class, PlayerResponseLite.class, PlayerDetailsResponse.class, PlayerDetailsResponseLite.class
        }) {
            assertThat(Arrays.stream(dto.getRecordComponents()).map(RecordComponent::getName))
                    .as(dto.getSimpleName())
                    .doesNotContain("rank", "seeded");
        }
    }
}
