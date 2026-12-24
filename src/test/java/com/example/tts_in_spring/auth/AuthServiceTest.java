package com.example.tts_in_spring.auth;

import com.example.tts_in_spring.auth.dto.LoginRequest;
import com.example.tts_in_spring.config.AppProperties;
import com.example.tts_in_spring.config.CompromisedPasswordService;
import com.example.tts_in_spring.emailer.EmailerService;
import com.example.tts_in_spring.exception.EmailNotVerifiedException;
import com.example.tts_in_spring.notification.NotificationService;
import com.example.tts_in_spring.password_reset_token.PasswordResetToken;
import com.example.tts_in_spring.password_reset_token.PasswordResetTokenRepository;
import com.example.tts_in_spring.password_reset_token.PasswordResetTokenService;
import com.example.tts_in_spring.security.JwtUtil;
import com.example.tts_in_spring.user.User;
import com.example.tts_in_spring.user.UserFinder;
import com.example.tts_in_spring.user.UserRepository;
import com.example.tts_in_spring.user.UserTestBuilder;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class AuthServiceTest {
    @Mock
    private UserRepository userRepository;

    @Mock
    private BCryptPasswordEncoder passwordEncoder;

    @Mock
    private PasswordResetTokenRepository passwordResetTokenRepository;

    @Mock
    private PasswordResetTokenService passwordResetTokenService;

    @Mock
    private EmailerService emailerService;

    @Mock
    private AppProperties appProperties;

    @Mock
    private UserFinder userFinder;

    @Mock
    private NotificationService notificationService;

    @Mock
    private CompromisedPasswordService compromisedPasswordService;

    @Mock
    private JwtUtil jwtUtil;

    @InjectMocks
    private AuthService authService;

    @Test
    void login_whenEmailVerified_returnsToken() {
        User user = UserTestBuilder.aUser().build();
        user.setEmailVerified(true);

        when(userFinder.getUserByEmailWithPasswordOrThrow("john.doe@example.com", "Hello123!")).thenReturn(user);
        when(jwtUtil.generateToken(user.getId(), user.getTokenVersion())).thenReturn("jwt");

        assertThat(authService.login(new LoginRequest("John.Doe@example.com", "Hello123!"))).isEqualTo("jwt");
    }

    @Test
    void login_whenEmailNotVerified_throwsAndIssuesNoToken() {
        User user = UserTestBuilder.aUser().build();

        when(userFinder.getUserByEmailWithPasswordOrThrow("john.doe@example.com", "Hello123!")).thenReturn(user);

        assertThatThrownBy(() -> authService.login(new LoginRequest("john.doe@example.com", "Hello123!")))
                .isInstanceOf(EmailNotVerifiedException.class);

        verify(jwtUtil, never()).generateToken(anyLong(), anyInt());
    }

    // Resetting a password proves the user controls the email, so it counts as verifying it
    @Test
    void resetPassword_whenEmailNotVerified_marksEmailVerified() {
        User user = UserTestBuilder.aUser().build();
        PasswordResetToken token = new PasswordResetToken();
        token.setUser(user);
        token.setToken("hashed-token");
        token.setExpiresAt(Instant.now().plus(10, ChronoUnit.MINUTES));

        when(passwordResetTokenService.hashToken("raw-token")).thenReturn("hashed-token");
        when(passwordResetTokenRepository.findByToken("hashed-token")).thenReturn(Optional.of(token));
        when(compromisedPasswordService.isCompromised("NewPassword1!")).thenReturn(false);

        authService.resetPassword("raw-token", "NewPassword1!");

        assertThat(user.isEmailVerified()).isTrue();
        assertThat(token.isUsed()).isTrue();
    }
}
