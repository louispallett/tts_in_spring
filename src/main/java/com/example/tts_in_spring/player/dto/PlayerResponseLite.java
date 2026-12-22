package com.example.tts_in_spring.player.dto;

import com.example.tts_in_spring.player_details.dto.PlayerDetailsResponse;

public record PlayerResponseLite(
        Long id,
        Long teamId,
        PlayerDetailsResponse playerDetails
) {}
