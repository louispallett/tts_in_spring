package com.example.tts_in_spring.user.dto;

import com.example.tts_in_spring.user.Role;

public record UserResponse(
        Long id,
        String firstName,
        String lastName,
        String email,
        boolean receivesEmails,
        Role role
) {}