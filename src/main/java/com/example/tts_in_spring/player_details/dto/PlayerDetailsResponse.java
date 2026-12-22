package com.example.tts_in_spring.player_details.dto;

import com.example.tts_in_spring.user.dto.UserResponseLite;

public record PlayerDetailsResponse(
        Long id,
        boolean male,
        UserResponseLite user
) {}
