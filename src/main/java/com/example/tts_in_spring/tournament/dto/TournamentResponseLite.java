package com.example.tts_in_spring.tournament.dto;

import com.example.tts_in_spring.tournament.Stage;

import java.time.Instant;

public record TournamentResponseLite (
        Long id,
        String name,
        Stage stage,
        boolean finishedEarly,
        boolean showMobile,
        Instant dateCreated
) {}
