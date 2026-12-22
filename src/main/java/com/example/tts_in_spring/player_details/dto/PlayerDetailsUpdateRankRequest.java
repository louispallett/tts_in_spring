package com.example.tts_in_spring.player_details.dto;

import jakarta.validation.constraints.Min;

public record PlayerDetailsUpdateRankRequest(
        @Min(1)
        int rank
) {}
