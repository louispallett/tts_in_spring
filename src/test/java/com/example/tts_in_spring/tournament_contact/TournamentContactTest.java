package com.example.tts_in_spring.tournament_contact;

import com.example.tts_in_spring.player_details.PlayerDetails;
import org.junit.jupiter.api.Test;

public class TournamentContactTest {
    @Test
    void settersAndGetters_workCorrectly() {
        TournamentContact tournamentContact = new TournamentContact();
        PlayerDetails playerDetails = new PlayerDetails();

        tournamentContact.setPlayerDetails(playerDetails);
        tournamentContact.setMobCode("+44");
        tournamentContact.setMobile("1234567890");
    }

}
