package com.example.tts_in_spring.player.dto;

import com.example.tts_in_spring.category.dto.CategoryResponseLite;
import com.example.tts_in_spring.player.PlayerStatus;

public record PlayerCategoryResponse(
        Long id,
        PlayerStatus status,
        CategoryResponseLite category
) {}
