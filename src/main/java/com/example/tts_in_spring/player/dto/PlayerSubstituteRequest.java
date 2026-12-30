package com.example.tts_in_spring.player.dto;

import jakarta.validation.constraints.NotNull;

public record PlayerSubstituteRequest(
        @NotNull(message = "Reserve player id cannot be null") Long reservePlayerId
) {}
