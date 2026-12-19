package com.example.tts_in_spring.category.dto;

import com.example.tts_in_spring.category.CategoryType;
import com.example.tts_in_spring.category.Eligibility;
import com.example.tts_in_spring.player.dto.PlayerHostResponseLite;
import com.example.tts_in_spring.team.dto.TeamResponseLite;
import com.example.tts_in_spring.tournament.dto.TournamentResponseLite;

import java.util.List;

public record CategoryHostResponse(
    Long id,
    CategoryType categoryType,
    String name,
    Eligibility eligibility,
    boolean doubles,
    TournamentResponseLite tournament,
    List<PlayerHostResponseLite> players,
    List<TeamResponseLite> teams
) {}