package com.example.tts_in_spring.category.dto;

import com.example.tts_in_spring.category.Eligibility;

public record CategoryResponseLite(
        Long id,
        String name,
	    Eligibility eligibility,
        boolean doubles
) {}
