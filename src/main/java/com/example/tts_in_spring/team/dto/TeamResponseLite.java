package com.example.tts_in_spring.team.dto;

import com.example.tts_in_spring.team.TeamStatus;

public record TeamResponseLite(
        Long id,
        TeamStatus status
) {}
