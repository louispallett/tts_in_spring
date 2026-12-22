package com.example.tts_in_spring.player_details.dto;

import com.example.tts_in_spring.tournament.Tournament;
import com.example.tts_in_spring.user.User;
import jakarta.validation.constraints.NotNull;

public record PlayerDetailsRequest(
        @NotNull Tournament tournament,
        @NotNull User user,
        boolean male
) {}
