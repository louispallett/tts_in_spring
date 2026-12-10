package com.example.tts_in_spring.tournament_contact;

import com.example.tts_in_spring.tournament.Tournament;
import com.example.tts_in_spring.user.User;
import org.junit.jupiter.api.Test;

public class TournamentContactTest {
    @Test
    void settersAndGetters_workCorrectly() {
        TournamentContact tournamentContact = new TournamentContact();
        Tournament tournament = new Tournament();
        User user = new User();

        tournamentContact.setUser(user);
        tournamentContact.setTournament(tournament);
        tournamentContact.setMobCode("+44");
        tournamentContact.setMobile("1234567890");
    }

}
