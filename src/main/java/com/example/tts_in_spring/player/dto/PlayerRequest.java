package com.example.tts_in_spring.player.dto;

import com.example.tts_in_spring.tournament_contact.TournamentContact;
import jakarta.validation.constraints.NotNull;

public record PlayerRequest (
    @NotNull(message = "Male boolean cannot be null")
    boolean male,
    TournamentContact tournamentContact,
    @NotNull(message = "categoryId cannot be null")
    Long categoryId
) {}
