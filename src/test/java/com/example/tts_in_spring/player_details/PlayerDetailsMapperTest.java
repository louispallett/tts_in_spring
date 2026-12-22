package com.example.tts_in_spring.player_details;

import com.example.tts_in_spring.player_details.dto.*;
import com.example.tts_in_spring.tournament.Tournament;
import com.example.tts_in_spring.tournament.TournamentTestBuilder;
import com.example.tts_in_spring.user.User;
import com.example.tts_in_spring.user.UserTestBuilder;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import static org.assertj.core.api.Assertions.assertThat;

public class PlayerDetailsMapperTest {
    private final PlayerDetailsMapper playerDetailsMapper = Mappers.getMapper(PlayerDetailsMapper.class);

    @Test
    void toResponse_mapsIdGenderAndUser() {
        PlayerDetailsResponse response = playerDetailsMapper.toResponse(
                PlayerDetailsTestBuilder.aPlayerDetails().build()
        );

        assertThat(response.id()).isEqualTo(500L);
        assertThat(response.male()).isTrue();
        assertThat(response.user()).isNotNull();
        assertThat(response.user().id()).isEqualTo(2L);
        assertThat(response.user().firstName()).isEqualTo("John");
        assertThat(response.user().lastName()).isEqualTo("Doe");
    }

    @Test
    void toResponseLite_mapsIdAndGender() {
        PlayerDetailsResponseLite response = playerDetailsMapper.toResponseLite(
                PlayerDetailsTestBuilder.aPlayerDetails().withMale(false).build()
        );

        assertThat(response.id()).isEqualTo(500L);
        assertThat(response.male()).isFalse();
    }

    @Test
    void toHostResponse_mapsRankSeededAndUser() {
        PlayerDetailsHostResponse response = playerDetailsMapper.toHostResponse(
                PlayerDetailsTestBuilder.aPlayerDetails().withSeeded(true).withRank(3).build()
        );

        assertThat(response.id()).isEqualTo(500L);
        assertThat(response.male()).isTrue();
        assertThat(response.seeded()).isTrue();
        assertThat(response.rank()).isEqualTo(3);
        assertThat(response.user()).isNotNull();
        assertThat(response.user().id()).isEqualTo(2L);
    }

    // Seeding and rank are set by the host later, so a new PlayerDetails must start unseeded and unranked.
    @Test
    void toEntity_mapsRequestAndLeavesIdUnsetAndSeedingAndRankAtDefaults() {
        Tournament tournament = TournamentTestBuilder.aTournament().build();
        User user = UserTestBuilder.aUser().build();

        PlayerDetails playerDetails = playerDetailsMapper.toEntity(new PlayerDetailsRequest(tournament, user, false));

        assertThat(playerDetails.getId()).isNull();
        assertThat(playerDetails.getTournament()).isSameAs(tournament);
        assertThat(playerDetails.getUser()).isSameAs(user);
        assertThat(playerDetails.isMale()).isFalse();
        assertThat(playerDetails.isSeeded()).isFalse();
        assertThat(playerDetails.getRank()).isEqualTo(1);
    }

    @Test
    void updateRankEntity_changesOnlyRank() {
        PlayerDetails playerDetails = PlayerDetailsTestBuilder.aPlayerDetails().withSeeded(true).withRank(1).build();

        playerDetailsMapper.updateRankEntity(new PlayerDetailsUpdateRankRequest(5), playerDetails);

        assertThat(playerDetails.getRank()).isEqualTo(5);
        assertThat(playerDetails.isSeeded()).isTrue();
        assertThat(playerDetails.isMale()).isTrue();
        assertThat(playerDetails.getId()).isEqualTo(500L);
    }

    @Test
    void updateSeededEntity_changesOnlySeeded() {
        PlayerDetails playerDetails = PlayerDetailsTestBuilder.aPlayerDetails().withSeeded(false).withRank(4).build();

        playerDetailsMapper.updateSeededEntity(new PlayerDetailsUpdateSeededRequest(true), playerDetails);

        assertThat(playerDetails.isSeeded()).isTrue();
        assertThat(playerDetails.getRank()).isEqualTo(4);
        assertThat(playerDetails.isMale()).isTrue();
        assertThat(playerDetails.getId()).isEqualTo(500L);
    }
}
