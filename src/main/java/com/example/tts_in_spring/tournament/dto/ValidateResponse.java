package com.example.tts_in_spring.tournament.dto;

import java.util.List;

public record ValidateResponse(
        boolean valid,
        List<CategoryValidation> categories
) {}
