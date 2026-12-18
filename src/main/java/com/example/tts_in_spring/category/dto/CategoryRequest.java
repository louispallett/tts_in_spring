package com.example.tts_in_spring.category.dto;

import com.example.tts_in_spring.category.Type;
import jakarta.validation.constraints.NotNull;

public record CategoryRequest (
    @NotNull(message = "Category Type is required")
    Type type,
    @NotNull(message = "tournamentId must not be null")
    Long tournamentId
) {}
