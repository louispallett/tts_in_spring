package com.example.tts_in_spring.player_details;

import com.example.tts_in_spring.player_details.dto.PlayerDetailsRequest;
import com.example.tts_in_spring.player_details.dto.PlayerDetailsUpdateRankRequest;
import com.example.tts_in_spring.tournament.TournamentTestBuilder;
import com.example.tts_in_spring.user.UserTestBuilder;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

public class PlayerDetailsValidationTest {
    private static ValidatorFactory factory;
    private static Validator validator;

    @BeforeAll
    static void setUp() {
        factory = Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();
    }

    @AfterAll
    static void tearDown() {
        factory.close();
    }

    @Test
    void updateRankRequest_withRankOfOne_isValid() {
        assertThat(validator.validate(new PlayerDetailsUpdateRankRequest(1))).isEmpty();
    }

    @Test
    void updateRankRequest_withRankBelowOne_isRejected() {
        assertThat(validator.validate(new PlayerDetailsUpdateRankRequest(0)))
                .extracting(v -> v.getPropertyPath().toString())
                .containsExactly("rank");
    }

    @Test
    void playerDetailsRequest_withTournamentAndUser_isValid() {
        PlayerDetailsRequest request = new PlayerDetailsRequest(
                TournamentTestBuilder.aTournament().build(),
                UserTestBuilder.aUser().build(),
                true
        );

        assertThat(validator.validate(request)).isEmpty();
    }

    @Test
    void playerDetailsRequest_withoutTournamentOrUser_isRejected() {
        assertThat(validator.validate(new PlayerDetailsRequest(null, null, true)))
                .extracting(ConstraintViolation::getPropertyPath)
                .extracting(Object::toString)
                .containsExactlyInAnyOrder("tournament", "user");
    }
}
