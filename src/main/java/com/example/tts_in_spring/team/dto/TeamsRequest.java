package com.example.tts_in_spring.team.dto;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

public record TeamsRequest(
        @NotEmpty List<@NotNull @Size(min = 2, max = 2) List<@NotNull Long>> teams
) {}
