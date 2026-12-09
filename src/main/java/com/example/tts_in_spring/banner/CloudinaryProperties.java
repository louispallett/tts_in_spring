package com.example.tts_in_spring.banner;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "cloudinary")
public record CloudinaryProperties(
        String cloud_name,
        String api_key,
        String api_secret
) {}
