package com.example.tts_in_spring.tournament_contact;

import com.example.tts_in_spring.player_details.PlayerDetails;
import com.example.tts_in_spring.player_details.PlayerDetailsTestBuilder;
import com.example.tts_in_spring.user.User;
import com.example.tts_in_spring.user.UserTestBuilder;

public class TournamentContactTestBuilder {
    private Long id = 50L;
    private final String mobCode = "+44";
    private final String mobile = "1234567890";
    private PlayerDetails playerDetails = PlayerDetailsTestBuilder.aPlayerDetails()
            .withUser(UserTestBuilder.aUser().build())
            .build();

    public static TournamentContactTestBuilder aTournamentContact() {
        return new TournamentContactTestBuilder();
    }

    // Sets the user on the contact's PlayerDetails.
    public TournamentContactTestBuilder withUser(User user) {
        this.playerDetails.setUser(user);
        return this;
    }

    public TournamentContactTestBuilder withPlayerDetails(PlayerDetails playerDetails) {
        this.playerDetails = playerDetails;
        return this;
    }

    public TournamentContact build() {
        TournamentContact tournamentContact = new TournamentContact();
        tournamentContact.setId(id);
        tournamentContact.setMobCode(mobCode);
        tournamentContact.setMobile(mobile);
        tournamentContact.setPlayerDetails(playerDetails);

        return tournamentContact;
    }
}
