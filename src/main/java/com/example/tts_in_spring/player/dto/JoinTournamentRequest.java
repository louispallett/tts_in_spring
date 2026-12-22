package com.example.tts_in_spring.player.dto;

import com.example.tts_in_spring.category.CategoryType;

import java.util.Set;

public record JoinTournamentRequest(
        boolean male,
    	Set<CategoryType> categories
) {}
