package com.example.tts_in_spring.tournament;

import lombok.Getter;

@Getter
public enum Stage {
    REGISTRATION("Registration"),
    REGISTRATION_CLOSED("Registration Closed"),
    DRAW("Draw"),
    PLAY("Play"),
    FINISHED("Finished");

    private final String displayStage;

    Stage(String displayStage) {
        this.displayStage = displayStage;
    }
}
