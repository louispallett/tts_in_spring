package com.example.tts_in_spring.category;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import static org.assertj.core.api.Assertions.assertThat;

class CategoryTypeTest {
    @ParameterizedTest
    @EnumSource(value = CategoryType.class, names = {"MEN_SINGLES", "WOMEN_SINGLES", "OPEN_SINGLES"})
    void singles_needFourPlayersAndNoEvenOrGenderRule(CategoryType type) {
        assertThat(type.minPlayers()).isEqualTo(4);
        assertThat(type.requiresEvenPlayers()).isFalse();
        assertThat(type.requiresGenderBalance()).isFalse();
    }

    @ParameterizedTest
    @EnumSource(value = CategoryType.class, names = {"MEN_DOUBLES", "WOMEN_DOUBLES", "MIXED_DOUBLES", "OPEN_DOUBLES"})
    void doubles_needEightPlayersAndAnEvenNumber(CategoryType type) {
        assertThat(type.minPlayers()).isEqualTo(8);
        assertThat(type.requiresEvenPlayers()).isTrue();
    }

    @ParameterizedTest
    @EnumSource(value = CategoryType.class, names = "MIXED_DOUBLES", mode = EnumSource.Mode.EXCLUDE)
    void onlyMixedDoubles_requiresGenderBalance(CategoryType type) {
        assertThat(type.requiresGenderBalance()).isFalse();
        assertThat(CategoryType.MIXED_DOUBLES.requiresGenderBalance()).isTrue();
    }
}
