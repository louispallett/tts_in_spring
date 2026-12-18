package com.example.tts_in_spring.tournament.dto;

import com.example.tts_in_spring.category.CategoryType;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.Set;

public record TournamentRequest (
    @NotBlank(message = "Name is required")
    @Size(max = 255, message = "Cannot be longer than 255 characters")
    String name,
    boolean showMobile,
    @NotEmpty(message = "At least one category must be selected")
    Set<@NotNull(message = "Category must not be null") CategoryType> categories
) {}

