package com.example.tts_in_spring.player.dto;

import com.example.tts_in_spring.player.PlayerStatus;
import com.example.tts_in_spring.category.dto.CategoryResponseLite;
import com.example.tts_in_spring.player_details.dto.PlayerDetailsHostResponse;
import com.example.tts_in_spring.team.dto.TeamResponseLite;

public record PlayerHostResponse(
        Long id,
        PlayerStatus status,
        PlayerDetailsHostResponse playerDetails,
        TeamResponseLite team,
        CategoryResponseLite category
) {}