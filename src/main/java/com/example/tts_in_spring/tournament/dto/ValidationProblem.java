package com.example.tts_in_spring.tournament.dto;

public record ValidationProblem(
        ValidationRule rule,
        String message
) {}
