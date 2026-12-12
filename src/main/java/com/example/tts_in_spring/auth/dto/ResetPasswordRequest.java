package com.example.tts_in_spring.auth.dto;

import com.example.tts_in_spring.validation.ValidPassword;
import jakarta.validation.constraints.NotBlank;

public record ResetPasswordRequest(
        @NotBlank(message = "Token cannot be blank")
        String token,
        @ValidPassword
        String newPassword
) {
}
