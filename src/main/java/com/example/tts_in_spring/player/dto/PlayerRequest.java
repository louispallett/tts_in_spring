package com.example.tts_in_spring.player.dto;

import com.example.tts_in_spring.category.Type;
import com.example.tts_in_spring.tournament_contact.TournamentContact;
import jakarta.validation.constraints.NotNull;

public record PlayerRequest (
    @NotNull(message = "Male boolean cannot be null")
    boolean male,
    @NotNull(message = "Category.Type cannot be null")
    Type name
) {}
