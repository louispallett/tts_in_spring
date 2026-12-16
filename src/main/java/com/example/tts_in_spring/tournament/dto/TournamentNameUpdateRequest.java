package com.example.tts_in_spring.tournament.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record TournamentNameUpdateRequest (
    @NotBlank(message = "Name is required")
    @Size(max = 255, message = "Cannot be longer than 255 characters")
    String name
) {}
