package com.example.tts_in_spring.tournament_contact;

import com.example.tts_in_spring.tournament.Tournament;
import com.example.tts_in_spring.tournament.TournamentTestBuilder;
import com.example.tts_in_spring.user.User;
import com.example.tts_in_spring.user.UserTestBuilder;

public class TournamentContactTestBuilder {
    private Long id = 50L;
    private final String mobCode = "+44";
    private final String mobile = "1234567890";
    private Tournament tournament = TournamentTestBuilder.aTournament().build();
    private User user = UserTestBuilder.aUser().build();

    public static TournamentContactTestBuilder aTournamentContact() {
        return new TournamentContactTestBuilder();
    }

    public TournamentContactTestBuilder withUser(User user) {
	    this.user = user;
	    return this;
    }

    public TournamentContactTestBuilder withTournament(Tournament tournament) {
	    this.tournament = tournament;
	    return this;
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
