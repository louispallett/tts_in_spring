package com.example.tts_in_spring.score;

import com.example.tts_in_spring.base.Base;
import com.example.tts_in_spring.match.Match;
import com.example.tts_in_spring.user.User;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.Immutable;

@Entity
@Immutable
@Table(name = "score", schema = "public")
@Getter
@NoArgsConstructor
public class Score extends Base {
    @OneToOne
    @JoinColumn(name = "match_id", nullable = false, unique = true)
    Match match;

    @ManyToOne
    @JoinColumn(name = "submitted_by", nullable = false)
    User submittedBy;

    // Score is immutable (no setters), so this is the only way to create one
    public Score(Match match, User submittedBy) {
        this.match = match;
        this.submittedBy = submittedBy;
    }
}
