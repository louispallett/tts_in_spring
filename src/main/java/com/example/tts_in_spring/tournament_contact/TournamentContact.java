package com.example.tts_in_spring.tournament_contact;

import com.example.tts_in_spring.base.Base;
import com.example.tts_in_spring.tournament.Tournament;
import com.example.tts_in_spring.user.User;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(
        name = "tournament_contact",
        schema = "public",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_tournament_contact_user_tournament",
                columnNames = {"user_id", "tournament_id"}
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

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "tournament_id", nullable = false)
    private Tournament tournament;

    public String getMobileNumber() {
        return mobCode + " " + mobile;
    }
}
