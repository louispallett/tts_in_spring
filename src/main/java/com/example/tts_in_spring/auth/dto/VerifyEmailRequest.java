package com.example.tts_in_spring.auth.dto;

import jakarta.validation.constraints.NotBlank;

public record VerifyEmailRequest(
        @NotBlank(message = "Token cannot be blank")
        String token
) {}
