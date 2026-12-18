package com.example.tts_in_spring.player.dto;

import com.example.tts_in_spring.category.CategoryType;
import jakarta.validation.constraints.NotNull;

public record PlayerRequest (
    @NotNull(message = "Male boolean cannot be null")
    boolean male,
    @NotNull(message = "Category.Type cannot be null")
    CategoryType name
) {}
