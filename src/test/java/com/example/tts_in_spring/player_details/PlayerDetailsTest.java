package com.example.tts_in_spring.player_details;

import com.example.tts_in_spring.tournament.Tournament;
import com.example.tts_in_spring.tournament.TournamentTestBuilder;
import com.example.tts_in_spring.user.User;
import com.example.tts_in_spring.user.UserTestBuilder;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

public class PlayerDetailsTest {
    @Test
    void settersAndGetters_workCorrectly() {
        PlayerDetails playerDetails = new PlayerDetails();
        User user = UserTestBuilder.aUser().build();
        Tournament tournament = TournamentTestBuilder.aTournament().build();

        playerDetails.setMale(true);
        playerDetails.setSeeded(true);
        playerDetails.setRank(4);
        playerDetails.setUser(user);
        playerDetails.setTournament(tournament);

        assertThat(playerDetails.isMale()).isTrue();
        assertThat(playerDetails.isSeeded()).isTrue();
        assertThat(playerDetails.getRank()).isEqualTo(4);
        assertThat(playerDetails.getUser()).isSameAs(user);
        assertThat(playerDetails.getTournament()).isSameAs(tournament);
    }

    @Test
    void newPlayerDetails_isUnseededRankOneWithNoPlayers() {
        PlayerDetails playerDetails = new PlayerDetails();

        assertThat(playerDetails.isSeeded()).isFalse();
        assertThat(playerDetails.getRank()).isEqualTo(1);
        assertThat(playerDetails.getPlayers()).isNotNull().isEmpty();
    }
}
