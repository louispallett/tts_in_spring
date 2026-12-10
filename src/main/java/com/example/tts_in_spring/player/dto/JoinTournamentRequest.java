package com.example.tts_in_spring.player.dto;

import com.example.tts_in_spring.tournament_contact.TournamentContact;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.util.List;

public record JoinTournamentRequest(
        @NotBlank String tournamentCode,
        @NotNull(message = "Male boolean cannot be null") boolean male,
        TournamentContact tournamentContact,
        @NotNull(message = "Category array cannot be null") List<Long> categories
) {}
