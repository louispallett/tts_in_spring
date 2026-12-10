package com.example.tts_in_spring.tournament_contact;

import com.example.tts_in_spring.tournament.Tournament;
import com.example.tts_in_spring.tournament.TournamentTestBuilder;
import com.example.tts_in_spring.user.User;
import com.example.tts_in_spring.user.UserTestBuilder;

public class TournamentContactTestBuilder {
    private Long id = 50L;
    private final String mobCode = "+44";
    private final String mobile = "1234567890";
    private final Tournament tournament = TournamentTestBuilder.aTournament().build();
    private final User user = UserTestBuilder.aUser().build();

    public static TournamentContactTestBuilder aTournamentContact() {
        return new TournamentContactTestBuilder();
    }

    public TournamentContact build() {
        TournamentContact tournamentContact = new TournamentContact();
        tournamentContact.setId(id);
        tournamentContact.setMobCode(mobCode);
        tournamentContact.setMobile(mobile);
        tournamentContact.setTournament(tournament);
        tournamentContact.setUser(user);

        return tournamentContact;
    }
}
