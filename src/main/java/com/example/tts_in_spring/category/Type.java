package com.example.tts_in_spring.category;

import lombok.Getter;

@Getter
public enum Type {
    MEN_SINGLES("Men's Singles", false),
    WOMEN_SINGLES("Women's Singles", false),
    MEN_DOUBLES("Men's Doubles", true),
    WOMEN_DOUBLES("Women's Doubles", true),
    MIXED_DOUBLES("Mixed Doubles", true);

    private final String displayName;
    private final boolean doubles;

    Type(String displayName, boolean doubles) {
        this.displayName = displayName;
	    this.doubles = doubles;
    }

}
