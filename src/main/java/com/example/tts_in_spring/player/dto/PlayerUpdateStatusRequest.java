package com.example.tts_in_spring.player.dto;

import com.example.tts_in_spring.player.PlayerStatus;
import jakarta.validation.constraints.NotNull;

public record PlayerUpdateStatusRequest(
        @NotNull(message = "Status cannot be null") PlayerStatus status
) {}
