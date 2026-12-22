package com.example.tts_in_spring.tournament_contact;

import com.example.tts_in_spring.base.Base;
import com.example.tts_in_spring.player_details.PlayerDetails;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(
        name = "tournament_contact",
        schema = "public",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_tournament_contact_player",
                columnNames = {"player_details_id"}
        )
)
@Getter
@Setter
@NoArgsConstructor
public class TournamentContact extends Base {
    @Column(nullable = false)
    private String mobCode;

    @Column(nullable = false)
    private String mobile;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "player_details_id", nullable = false)
    private PlayerDetails playerDetails;

    public String getMobileNumber() {
        return mobCode + " " + mobile;
    }
}
