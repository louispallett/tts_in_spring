package com.example.tts_in_spring.player_details;

import com.example.tts_in_spring.tournament.Tournament;
import com.example.tts_in_spring.tournament.TournamentTestBuilder;
import com.example.tts_in_spring.user.User;
import com.example.tts_in_spring.user.UserTestBuilder;

public class PlayerDetailsTestBuilder {
    private Long id = 500L;
    private boolean male = true;
    private boolean seeded = false;
    private int rank = 1;
    private User user = UserTestBuilder.aUser().withId(2L).build();
    private Tournament tournament = TournamentTestBuilder.aTournament().build();

    public static PlayerDetailsTestBuilder aPlayerDetails() {
        return new PlayerDetailsTestBuilder();
    }

    public PlayerDetailsTestBuilder withId(Long id) {
        this.id = id;
        return this;
    }

    public PlayerDetailsTestBuilder withMale(boolean male) {
        this.male = male;
        return this;
    }

    public PlayerDetailsTestBuilder withSeeded(boolean seeded) {
        this.seeded = seeded;
        return this;
    }

    public PlayerDetailsTestBuilder withRank(int rank) {
        this.rank = rank;
        return this;
    }

    public PlayerDetailsTestBuilder withUser(User user) {
        this.user = user;
        return this;
    }

    public PlayerDetailsTestBuilder withTournament(Tournament tournament) {
        this.tournament = tournament;
        return this;
    }

    public PlayerDetails build() {
        PlayerDetails playerDetails = new PlayerDetails();
        playerDetails.setId(id);
        playerDetails.setMale(male);
        playerDetails.setSeeded(seeded);
        playerDetails.setRank(rank);
        playerDetails.setUser(user);
        playerDetails.setTournament(tournament);

        return playerDetails;
    }
}
