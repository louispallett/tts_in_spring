package com.example.tts_in_spring.team;

import com.example.tts_in_spring.category.Category;
import com.example.tts_in_spring.base.Base;
import com.example.tts_in_spring.participant.Participant;
import com.example.tts_in_spring.player.Player;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.ColumnDefault;

import java.util.ArrayList;
import java.util.List;

/* Note on Team model
 * Note that this model really takes all it's static information dynamically from its players array. For example, I have
 * removed 'rank' since we can simply get this by calculating:
 *      player[0].rank + player[1].rank
 * Equally, we can display the name by concatenating:
 *      player[0].firstName + " " + player[0].lastname + " and " + player[1].firstName + " " + player[1].lastname
 * Note that the players array must ALWAYS be equal to exactly 2 in size. Add a checker when returning this information.
*/

@Entity
@Table(name = "team", schema = "public")
@Getter
@Setter
@NoArgsConstructor
public class Team extends Base {
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "category_id", nullable = false)
    private Category category;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    @ColumnDefault("'ACTIVE'")
    private TeamStatus status = TeamStatus.ACTIVE;

    // The two players this team was made with, which never changes, so results it has played stay correct. If one of them
    // is replaced, the other also joins a new team. Player.team is the player's current team.
    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(
            name = "team_player",
            schema = "public",
            joinColumns = @JoinColumn(name = "team_id"),
            inverseJoinColumns = @JoinColumn(name = "player_id")
    )
    private List<Player> players = new ArrayList<>();

    @OneToMany(mappedBy = "team", fetch = FetchType.LAZY)
    private List<Participant> participants = new ArrayList<>();
}
