package com.example.tts_in_spring.player;

import com.example.tts_in_spring.player_details.PlayerDetails;
import com.example.tts_in_spring.player_details.PlayerDetailsTestBuilder;
import com.example.tts_in_spring.user.UserTestBuilder;
import com.example.tts_in_spring.category.Category;
import com.example.tts_in_spring.category.CategoryTestBuilder;
import com.example.tts_in_spring.team.Team;
import com.example.tts_in_spring.user.User;

public class PlayerTestBuilder {
    private Long id = 1000L;
    private User user = UserTestBuilder.aUser().withId(2L).build();
    private Category category = CategoryTestBuilder.aCategory().build();
    private Team team = null;
    private PlayerDetails playerDetails = null;

    public static PlayerTestBuilder aPlayer() {
        return new PlayerTestBuilder();
    }

    public PlayerTestBuilder withId(Long id) {
        this.id = id;
        return this;
    }

    // The user for the player's default PlayerDetails. Ignored if withPlayerDetails is used.
    public PlayerTestBuilder withUser(User user) {
        this.user = user;
        return this;
    }

    public PlayerTestBuilder withCategory(Category category) {
        this.category = category;
        return this;
    }

    public PlayerTestBuilder withTeam(Team team) {
        this.team = team;
        return this;
    }

    public PlayerTestBuilder withPlayerDetails(PlayerDetails playerDetails) {
        this.playerDetails = playerDetails;
        return this;
    }

    // Unless given one, each player gets its own PlayerDetails (male, unseeded, rank 0) for its user, in its
    // category's tournament. Gender, seeding and rank are set through player.getPlayerDetails().
    public Player build() {
        Player player = new Player();
        player.setId(id);
        player.setCategory(category);
        player.setTeam(team);
        player.setPlayerDetails(playerDetails != null
                ? playerDetails
                : PlayerDetailsTestBuilder.aPlayerDetails()
                        .withUser(user)
                        .withTournament(category == null ? null : category.getTournament())
                        .build());

        return player;
    }

}
