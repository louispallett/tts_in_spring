package com.example.tts_in_spring.user.dto;

import com.example.tts_in_spring.notification.dto.NotificationResponseLite;
import com.example.tts_in_spring.observer.dto.ObserverResponseLite;
import com.example.tts_in_spring.player.dto.PlayerResponseLite;
import com.example.tts_in_spring.tournament.dto.TournamentResponseLite;
import com.example.tts_in_spring.user.Role;

import java.util.List;

public record UserResponse(
        Long id,
        String firstName,
        String lastName,
        String email,
        boolean receivesEmails,
        Role role,
        List<TournamentResponseLite> tournaments,
        List<PlayerResponseLite> players,
        List<ObserverResponseLite> observers,
        List<NotificationResponseLite> notifications
) {}