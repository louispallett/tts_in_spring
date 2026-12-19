package com.example.tts_in_spring.player.dto;

public record PlayerHostResponseLite(
        Long id,
        String name,
        boolean male,
        boolean seeded,
        int rank,
        Long teamId
) {}