package com.example.tts_in_spring.banner.dto;

import jakarta.annotation.Nullable;

public record BannerUpdateRecord(
        String name,
        @Nullable String caption,
        @Nullable String alternativeText,
        String url,
        String cloudinaryId
) {}
