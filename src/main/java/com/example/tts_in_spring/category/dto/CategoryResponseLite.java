package com.example.tts_in_spring.category.dto;

import com.example.tts_in_spring.category.CategoryType;
import com.example.tts_in_spring.category.Eligibility;

public record CategoryResponseLite(
        Long id,
		CategoryType categoryType,
        String name,
	    Eligibility eligibility,
        boolean doubles
) {}
