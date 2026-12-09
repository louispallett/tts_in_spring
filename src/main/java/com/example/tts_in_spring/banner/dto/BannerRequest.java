package com.example.tts_in_spring.banner.dto;

import jakarta.validation.constraints.NotNull;

public record BannerRequest(
        String caption,
        String alternativeText,
        @NotNull(message = "postId cannot be null")
        Long postId
) {}
