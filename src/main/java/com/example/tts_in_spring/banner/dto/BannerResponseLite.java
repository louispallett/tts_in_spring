package com.example.tts_in_spring.banner.dto;

public record BannerResponseLite(
        Long id,
        String name,
        String url,
        String cloudinaryId,
        String caption,
        String alternativeText
) {}
