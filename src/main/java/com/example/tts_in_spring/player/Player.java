package com.example.tts_in_spring.player;

import com.example.tts_in_spring.category.Category;
import com.example.tts_in_spring.base.Base;
import com.example.tts_in_spring.player_details.PlayerDetails;
import com.example.tts_in_spring.team.Team;
import com.example.tts_in_spring.participant.Participant;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "player", schema = "public")
@Getter
@Setter
@NoArgsConstructor
public class Player extends Base {
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PlayerStatus status = PlayerStatus.ACTIVE;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "player_details_id", nullable = false)
    private PlayerDetails playerDetails;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "category_id", nullable = false)
    private Category category;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "team_id")
    private Team team;

    @OneToMany(mappedBy = "player", fetch = FetchType.LAZY)
    private List<Participant> participants = new ArrayList<>();
}
