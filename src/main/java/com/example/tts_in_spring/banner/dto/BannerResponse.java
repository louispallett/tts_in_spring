package com.example.tts_in_spring.banner.dto;

import com.example.tts_in_spring.post.dto.PostResponseLite;

public record BannerResponse(
        Long id,
        String name,
        String url,
        String cloudinaryId,
        String caption,
        String alternativeText,
        PostResponseLite post
) {}
