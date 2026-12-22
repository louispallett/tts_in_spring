package com.example.tts_in_spring.player.dto;

import com.example.tts_in_spring.category.CategoryType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.NotEmpty;

import java.util.Set;

public record JoinTournamentRequestParent(
        @NotBlank String tournamentCode,
        @NotNull(message = "Male boolean cannot be null") boolean male,
        String mobCode,
        String mobile,
	    @NotEmpty(message = "At least one category must be selected")
	    Set<@NotNull(message = "Category must not be null") CategoryType> categories
) {}
