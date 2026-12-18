package com.example.tts_in_spring.tournament.dto;

import com.example.tts_in_spring.category.CategoryType;

import java.util.List;

public record CategoryValidation(
        Long categoryId,
        CategoryType type,
        String name,
        int playerCount,
        int maleCount,
        int femaleCount,
        boolean valid,
        List<ValidationProblem> problems
) {}
