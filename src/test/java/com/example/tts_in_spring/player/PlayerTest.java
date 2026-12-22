package com.example.tts_in_spring.player;

import com.example.tts_in_spring.category.Category;
import com.example.tts_in_spring.player_details.PlayerDetails;
import com.example.tts_in_spring.team.Team;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

public class PlayerTest {
   @Test
    void settersAndGetters_workCorrectly() {
       Player player = new Player();
       PlayerDetails playerDetails = new PlayerDetails();
       Category category = new Category();
       Team team = new Team();

       player.setStatus(PlayerStatus.RESERVE);
       player.setPlayerDetails(playerDetails);
       player.setCategory(category);
       player.setTeam(team);

       assertThat(player.getStatus()).isEqualTo(PlayerStatus.RESERVE);
       assertThat(player.getPlayerDetails()).isSameAs(playerDetails);
       assertThat(player.getCategory()).isSameAs(category);
       assertThat(player.getTeam()).isSameAs(team);
   }
}
