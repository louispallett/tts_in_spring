package com.example.tts_in_spring.tournament_contact.dto;

import com.example.tts_in_spring.user.dto.UserResponseLite;

public record TournamentContactResponse(
        Long id,
        String mobCode,
        String mobile,
        UserResponseLite userResponseLite
) {}
