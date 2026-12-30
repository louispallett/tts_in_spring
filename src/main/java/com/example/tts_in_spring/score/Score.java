package com.example.tts_in_spring.score;

import com.example.tts_in_spring.base.Base;
import com.example.tts_in_spring.match.Match;
import com.example.tts_in_spring.user.User;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;

// A record of who submitted a match's score, which never changes, and which host last corrected it, if any.
@Entity
@Table(name = "score", schema = "public")
@Getter
@NoArgsConstructor
public class Score extends Base {
    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "match_id", nullable = false, unique = true, updatable = false)
    Match match;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "submitted_by", nullable = false, updatable = false)
    User submittedBy;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "corrected_by")
    User correctedBy;

    @Column
    Instant correctedAt;

    public Score(Match match, User submittedBy) {
        this.match = match;
        this.submittedBy = submittedBy;
    }

    public void recordCorrection(User correctedBy) {
        this.correctedBy = correctedBy;
        this.correctedAt = Instant.now();
    }
}
