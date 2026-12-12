package com.example.tts_in_spring.user.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UserUpdateRequest (
    @NotBlank(message = "First name is required")
    @Size(max = 255, message = "Cannot be longer than 255 characters")
    String firstName,
    @NotBlank(message = "Last name is required")
    @Size(max = 255, message = "Cannot be longer than 255 characters")
    String lastName,
    @NotBlank(message = "Email is required")
    @Email(message = "Email must be valid")
    String email
) {}
