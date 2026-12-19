package com.example.tts_in_spring.category;

import lombok.Getter;

@Getter
public enum CategoryType {
    MEN_SINGLES("Men's Singles", false, Eligibility.MALE),
    WOMEN_SINGLES("Women's Singles", false, Eligibility.FEMALE),
    MEN_DOUBLES("Men's Doubles", true, Eligibility.MALE),
    WOMEN_DOUBLES("Women's Doubles", true, Eligibility.FEMALE),
    MIXED_DOUBLES("Mixed Doubles", true, Eligibility.MIXED),
    OPEN_SINGLES("Open Singles", false, Eligibility.OPEN),
    OPEN_DOUBLES("Open Doubles", true, Eligibility.OPEN);

    private static final int SINGLES_MIN_PLAYERS = 4;
    private static final int DOUBLES_MIN_PLAYERS = 8;

    private final String displayName;
    private final boolean doubles;
    private final Eligibility eligibility;

    CategoryType(String displayName, boolean doubles, Eligibility eligibility) {
        this.displayName = displayName;
	    this.doubles = doubles;
	    this.eligibility = eligibility;
    }

    public boolean accepts (boolean male) {
	    return eligibility.accepts(male);
    }

    public int minPlayers() {
        return doubles ? DOUBLES_MIN_PLAYERS : SINGLES_MIN_PLAYERS;
    }

    public boolean requiresEvenPlayers() {
        return doubles;
    }

    public boolean requiresGenderBalance() {
        return eligibility == Eligibility.MIXED;
    }
}
