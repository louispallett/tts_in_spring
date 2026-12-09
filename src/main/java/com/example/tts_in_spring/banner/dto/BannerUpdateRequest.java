package com.example.tts_in_spring.banner.dto;

public record BannerUpdateRequest(
        String caption,
        String alternativeText
) {}
