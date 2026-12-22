package com.example.tts_in_spring.player_details.dto;

import com.example.tts_in_spring.user.dto.UserResponseLite;

public record PlayerDetailsHostResponse(
        Long id,
        boolean male,
        boolean seeded,
        int rank,
        UserResponseLite user
) {}
