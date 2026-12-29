package com.example.tts_in_spring.email_verification_token;

import com.example.tts_in_spring.config.AppProperties;
import com.example.tts_in_spring.emailer.EmailerService;
import com.example.tts_in_spring.exception.ConflictException;
import com.example.tts_in_spring.exception.InvalidTokenException;
import com.example.tts_in_spring.exception.TooManyRequestsException;
import com.example.tts_in_spring.notification.NotificationService;
import com.example.tts_in_spring.password_reset_token.PasswordResetTokenService;
import com.example.tts_in_spring.security.AttemptLimiter;
import com.example.tts_in_spring.user.User;
import com.example.tts_in_spring.user.UserFinder;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class EmailVerificationTokenService {
    private final EmailVerificationTokenRepository emailVerificationTokenRepository;
    private final PasswordResetTokenService passwordResetTokenService;
    private final UserFinder userFinder;
    private final EmailerService emailerService;
    private final NotificationService notificationService;
    private final AppProperties appProperties;
    private final AttemptLimiter resendLimiter = new AttemptLimiter(3, Duration.ofMinutes(30));

    @Transactional
    public void send(User user, String email) {
        emailVerificationTokenRepository.invalidateAllForUser(user.getId());

        String rawToken = passwordResetTokenService.generateRawToken();
        EmailVerificationToken token = new EmailVerificationToken();
        token.setUser(user);
        token.setEmail(email);
        token.setToken(passwordResetTokenService.hashToken(rawToken));
        token.setExpiresAt(Instant.now().plus(24, ChronoUnit.HOURS));
        emailVerificationTokenRepository.save(token);

        emailerService.sendEmail(
                email,
                "TTS: Confirm your email",
                """
                    <p>Please <a ses:no-track href="%s/auth/verify-email?token=%s">confirm your email address</a>.</p>
                    <p>This link expires in 24 hours. If you didn't request this, ignore this email.</p>
                """.formatted(appProperties.frontendUrl(), rawToken)
        );
    }

    @Transactional
    public void resend(String rawEmail) {
        String email = rawEmail.toLowerCase(Locale.ROOT).trim();
        if (!resendLimiter.tryAttempt(email)) {
            throw new TooManyRequestsException("Too many requests. Please try again in 30 minutes.");
        }

        userFinder.findByEmailAndDeletedAtIsNull(email)
                .filter(user -> !user.isEmailVerified())
                .ifPresent(user -> send(user, email));
    }

    @Transactional
    public void verify(String rawToken) {
        EmailVerificationToken token = emailVerificationTokenRepository.findByToken(passwordResetTokenService.hashToken(rawToken))
                .filter(t -> !t.isUsed() && t.getExpiresAt().isAfter(Instant.now()))
                .filter(t -> t.getUser().getDeletedAt() == null)
                .orElseThrow(() -> new InvalidTokenException("Invalid or expired token"));

        User user = token.getUser();
        userFinder.findByEmail(token.getEmail())
                .filter(other -> !other.getId().equals(user.getId()))
                .ifPresent(other -> {
                    throw new ConflictException("Email" + other.getEmail() + " is already registered");
                });

        boolean firstVerification = !user.isEmailVerified();
        user.setEmail(token.getEmail());
        user.setEmailVerified(true);
        token.setUsed(true);
        if (firstVerification)
            notificationService.handleWelcomeNotification(user);
    }
}
