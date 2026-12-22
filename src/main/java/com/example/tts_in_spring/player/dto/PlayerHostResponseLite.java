package com.example.tts_in_spring.player.dto;

import com.example.tts_in_spring.player_details.dto.PlayerDetailsHostResponse;

public record PlayerHostResponseLite(
        Long id,
        PlayerDetailsHostResponse playerDetails,
        Long teamId
) {}