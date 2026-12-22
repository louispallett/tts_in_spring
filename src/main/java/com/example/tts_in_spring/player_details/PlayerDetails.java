package com.example.tts_in_spring.player_details;

import com.example.tts_in_spring.base.Base;
import com.example.tts_in_spring.player.Player;
import com.example.tts_in_spring.tournament.Tournament;
import com.example.tts_in_spring.user.User;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(
        name = "player_details",
        schema = "public",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_player_details_user_tournament",
                columnNames = {"user_id", "tournament_id"}
        )
)
@Getter
@Setter
@NoArgsConstructor
public class PlayerDetails extends Base {
    @Column(nullable = false)
    private boolean male;

    @Column(nullable = false)
    private boolean seeded = false;

    @Column(nullable = false)
    private int rank = 1;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "tournament_id", nullable = false)
    private Tournament tournament;

    @OneToMany(mappedBy = "playerDetails", fetch = FetchType.LAZY)
    List<Player> players = new ArrayList<>();
}
