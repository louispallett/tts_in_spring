package com.example.tts_in_spring.user.dto;

import com.example.tts_in_spring.validation.ValidPassword;
import jakarta.validation.constraints.NotBlank;

public record UserUpdatePasswordRequest (
    @NotBlank(message = "Current Password is required")
    String currentPassword,
    @ValidPassword
    String newPassword,
    @NotBlank(message = "Confirm new password is required")
    String confirmNewPassword
) {}
