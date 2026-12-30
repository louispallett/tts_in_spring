package com.example.tts_in_spring.player.dto;

import com.example.tts_in_spring.player.PlayerStatus;
import com.example.tts_in_spring.category.dto.CategoryResponseLite;
import com.example.tts_in_spring.player_details.dto.PlayerDetailsResponse;
import com.example.tts_in_spring.team.dto.TeamResponseLite;

public record PlayerResponse (
        Long id,
        PlayerStatus status,
        PlayerDetailsResponse playerDetails,
        TeamResponseLite team,
        CategoryResponseLite category
) {}
