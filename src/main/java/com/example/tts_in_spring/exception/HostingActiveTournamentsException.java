package com.example.tts_in_spring.exception;

import com.example.tts_in_spring.tournament.dto.TournamentResponseLite;
import lombok.Getter;

import java.util.List;

// Thrown when a user tries to delete their account while hosting tournaments that are not FINISHED.
// The frontend uses the list to offer "finish early" or "delete" for each tournament.
@Getter
public class HostingActiveTournamentsException extends RuntimeException {
    public static final String CODE = "HOSTING_ACTIVE_TOURNAMENTS";

    private final List<TournamentResponseLite> tournaments;

    public HostingActiveTournamentsException(List<TournamentResponseLite> tournaments) {
        super("You are hosting tournaments that have not finished. Finish or delete them before deleting your account.");
        this.tournaments = tournaments;
    }
}
