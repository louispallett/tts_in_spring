package com.example.tts_in_spring.auth;

import com.example.tts_in_spring.auth.dto.LoginRequest;
import com.example.tts_in_spring.config.AppProperties;
import com.example.tts_in_spring.config.CompromisedPasswordService;
import com.example.tts_in_spring.emailer.EmailerService;
import com.example.tts_in_spring.exception.EmailNotVerifiedException;
import com.example.tts_in_spring.exception.GenericBadRequestException;
import com.example.tts_in_spring.exception.InvalidTokenException;
import com.example.tts_in_spring.exception.TooManyRequestsException;
import com.example.tts_in_spring.notification.NotificationService;
import com.example.tts_in_spring.password_reset_token.PasswordResetToken;
import com.example.tts_in_spring.password_reset_token.PasswordResetTokenRepository;
import com.example.tts_in_spring.password_reset_token.PasswordResetTokenService;
import com.example.tts_in_spring.security.AttemptLimiter;
import com.example.tts_in_spring.security.JwtUtil;
import com.example.tts_in_spring.user.User;
import com.example.tts_in_spring.user.UserFinder;
import com.example.tts_in_spring.user.UserRepository;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseCookie;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Locale;
import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthService {
    private final UserRepository userRepository;
    private final BCryptPasswordEncoder passwordEncoder;
    private final PasswordResetTokenRepository passwordResetTokenRepository;
    private final PasswordResetTokenService passwordResetTokenService;
    private final EmailerService emailerService;
    private final AppProperties appProperties;
    private final UserFinder userFinder;
    private final NotificationService notificationService;
    private final CompromisedPasswordService compromisedPasswordService;
    private final JwtUtil jwtUtil;
    @Value("${cookie.secure}")
    private boolean secureCookie;
    private final AttemptLimiter loginLimiter = new AttemptLimiter(10, Duration.ofMinutes(15));
    private final AttemptLimiter resetEmailLimiter = new AttemptLimiter(3, Duration.ofMinutes(30));

    @Transactional(readOnly = true)
    public String login(LoginRequest loginRequest) {
        String email = loginRequest.email().toLowerCase(Locale.ROOT);
        if (!loginLimiter.tryAttempt(email)) {
            throw new TooManyRequestsException("Too many sign-in attempts. Please try again in 15 minutes, or reset your password.");
        }

        User user = userFinder.getUserByEmailWithPasswordOrThrow(email, loginRequest.password());
        loginLimiter.reset(email);

        if (!user.isEmailVerified())
            throw new EmailNotVerifiedException();

        return jwtUtil.generateToken(user.getId(), user.getTokenVersion());
    }

    @Transactional(readOnly = true)
    public String issueToken(Long userId) {
        User user = userFinder.getUserOrThrow(userId);
        return jwtUtil.generateToken(user.getId(), user.getTokenVersion());
    }

    public ResponseCookie createSessionCookie(String token) {
        return ResponseCookie.from("jwt", token)
                .httpOnly(true)
                .secure(secureCookie)
                .sameSite("Lax")
                .path("/")
                .maxAge(Duration.ofMillis(jwtUtil.getExpiration()))
                .build();
    }

    @Transactional
    public void requestPasswordReset(String email) {
        String normalisedEmail = email.toLowerCase(Locale.ROOT);
        if (!resetEmailLimiter.tryAttempt(normalisedEmail)) {
            throw new TooManyRequestsException("Too many password reset requests. Please use the latest email we sent you, or try again in 30 minutes.");
        }

        Optional<User> userOpt = userRepository.findByEmailAndDeletedAtIsNull(normalisedEmail);

        if (userOpt.isEmpty())
            return;

        User user = userOpt.get();

        passwordResetTokenRepository.invalidateAllForUser(user.getId());

        String rawToken = passwordResetTokenService.generateRawToken();
        PasswordResetToken token = new PasswordResetToken();
        token.setUser(user);
        token.setToken(passwordResetTokenService.hashToken(rawToken));
        token.setExpiresAt(Instant.now().plus(30, ChronoUnit.MINUTES));
        passwordResetTokenRepository.save(token);

        String html = """
                <p>Dear <b>%s</b>,</p>
                <p>Please click <a ses:no-track href="%s/auth/forgot-password/reset?token=%s">here</a> to reset your password.</p>
                """
                .formatted(
                        user.getFirstName(),
                        appProperties.frontendUrl(),
                        rawToken
                );

        emailerService.sendEmail(
                email,
                "Tennis Tournament Creator: Password Reset Request",
                html
        );
    }

    @Transactional
    public void resetPassword(String rawToken, String newPassword) {
        String hash = passwordResetTokenService.hashToken(rawToken);
        PasswordResetToken token = passwordResetTokenRepository.findByToken(hash)
                .orElseThrow(() -> new InvalidTokenException("Invalid or expired token"));

        if (token.isUsed() || token.getExpiresAt().isBefore(Instant.now())) {
            throw new InvalidTokenException("Invalid or expired token");
        }

        if (compromisedPasswordService.isCompromised(newPassword)) {
            throw new GenericBadRequestException("The provided password has appeared in a data breach. We ran your password against a well-known list of exposed passwords, which cyber criminals will often use when attempting to gain access to accounts, and the password you provided showed up. Please choose a different password.");
        }

        User user = token.getUser();
        user.setPassword(passwordEncoder.encode(newPassword));
        user.invalidateSessions();
        userRepository.save(user);
        loginLimiter.reset(user.getEmail());
        user.setEmailVerified(true);

        token.setUsed(true);
        passwordResetTokenRepository.save(token);

        notificationService.handleResetPasswordNotification(user);
    }

    public void logout(HttpServletResponse responses) {
        Cookie cookie = new Cookie("jwt", null);
        cookie.setMaxAge(0);
        cookie.setPath("/");
        cookie.setHttpOnly(true);
        cookie.setSecure(secureCookie);
        responses.addCookie(cookie);
    }
}
