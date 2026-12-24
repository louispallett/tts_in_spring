package com.example.tts_in_spring.email_verification_token;

import com.example.tts_in_spring.config.AppProperties;
import com.example.tts_in_spring.emailer.EmailerService;
import com.example.tts_in_spring.exception.ConflictException;
import com.example.tts_in_spring.exception.InvalidTokenException;
import com.example.tts_in_spring.exception.TooManyRequestsException;
import com.example.tts_in_spring.notification.NotificationService;
import com.example.tts_in_spring.password_reset_token.PasswordResetTokenService;
import com.example.tts_in_spring.user.User;
import com.example.tts_in_spring.user.UserFinder;
import com.example.tts_in_spring.user.UserTestBuilder;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class EmailVerificationTokenServiceTest {
    private static final String FRONTEND_URL = "https://frontend.test";
    private static final String RAW_TOKEN = "raw-token";
    private static final String HASHED_TOKEN = "hashed-token";

    @Mock
    private EmailVerificationTokenRepository emailVerificationTokenRepository;

    @Mock
    private PasswordResetTokenService passwordResetTokenService;

    @Mock
    private UserFinder userFinder;

    @Mock
    private EmailerService emailerService;

    @Mock
    private NotificationService notificationService;

    private EmailVerificationTokenService emailVerificationTokenService;

    // Built by hand rather than with @InjectMocks, as AppProperties is a record holding a real value
    @BeforeEach
    void setUp() {
        emailVerificationTokenService = new EmailVerificationTokenService(
                emailVerificationTokenRepository,
                passwordResetTokenService,
                userFinder,
                emailerService,
                notificationService,
                new AppProperties(FRONTEND_URL)
        );
    }

    private EmailVerificationToken buildToken(User user, String email) {
        EmailVerificationToken token = new EmailVerificationToken();
        token.setUser(user);
        token.setEmail(email);
        token.setToken(HASHED_TOKEN);
        token.setExpiresAt(Instant.now().plus(1, ChronoUnit.HOURS));
        return token;
    }

    // send

    @Test
    void send_invalidatesOldTokensSavesHashedTokenAndEmailsLink() {
        User user = UserTestBuilder.aUser().build();
        when(passwordResetTokenService.generateRawToken()).thenReturn(RAW_TOKEN);
        when(passwordResetTokenService.hashToken(RAW_TOKEN)).thenReturn(HASHED_TOKEN);

        emailVerificationTokenService.send(user, "new.email@example.com");

        verify(emailVerificationTokenRepository).invalidateAllForUser(user.getId());

        ArgumentCaptor<EmailVerificationToken> captor = ArgumentCaptor.forClass(EmailVerificationToken.class);
        verify(emailVerificationTokenRepository).save(captor.capture());
        EmailVerificationToken saved = captor.getValue();
        assertThat(saved.getUser()).isEqualTo(user);
        assertThat(saved.getEmail()).isEqualTo("new.email@example.com");
        assertThat(saved.getToken()).isEqualTo(HASHED_TOKEN);
        assertThat(saved.isUsed()).isFalse();
        assertThat(saved.getExpiresAt()).isCloseTo(Instant.now().plus(24, ChronoUnit.HOURS), within(1, ChronoUnit.MINUTES));

        // The raw token goes in the email; only its hash is stored
        verify(emailerService).sendEmail(
                eq("new.email@example.com"),
                anyString(),
                contains(FRONTEND_URL + "/auth/verify-email?token=" + RAW_TOKEN)
        );
    }

    @Test
    void send_invalidatesOldTokensBeforeSavingNewOne() {
        User user = UserTestBuilder.aUser().build();
        when(passwordResetTokenService.generateRawToken()).thenReturn(RAW_TOKEN);
        when(passwordResetTokenService.hashToken(RAW_TOKEN)).thenReturn(HASHED_TOKEN);

        emailVerificationTokenService.send(user, user.getEmail());

        var inOrder = inOrder(emailVerificationTokenRepository);
        inOrder.verify(emailVerificationTokenRepository).invalidateAllForUser(user.getId());
        inOrder.verify(emailVerificationTokenRepository).save(any(EmailVerificationToken.class));
    }

    // resend

    @Test
    void resend_whenUserUnverified_sendsToLowerCasedEmail() {
        User user = UserTestBuilder.aUser().build();
        when(userFinder.findByEmailAndDeletedAtIsNull("john.doe@example.com")).thenReturn(Optional.of(user));
        when(passwordResetTokenService.generateRawToken()).thenReturn(RAW_TOKEN);
        when(passwordResetTokenService.hashToken(RAW_TOKEN)).thenReturn(HASHED_TOKEN);

        emailVerificationTokenService.resend("John.Doe@Example.com");

        verify(emailVerificationTokenRepository).save(any(EmailVerificationToken.class));
        verify(emailerService).sendEmail(eq("john.doe@example.com"), anyString(), anyString());
    }

    @Test
    void resend_whenEmailHasSurroundingWhitespace_trimsBeforeLookupAndSend() {
        User user = UserTestBuilder.aUser().build();
        when(userFinder.findByEmailAndDeletedAtIsNull("john.doe@example.com")).thenReturn(Optional.of(user));
        when(passwordResetTokenService.generateRawToken()).thenReturn(RAW_TOKEN);
        when(passwordResetTokenService.hashToken(RAW_TOKEN)).thenReturn(HASHED_TOKEN);

        emailVerificationTokenService.resend("  John.Doe@Example.com  ");

        ArgumentCaptor<EmailVerificationToken> captor = ArgumentCaptor.forClass(EmailVerificationToken.class);
        verify(emailVerificationTokenRepository).save(captor.capture());
        assertThat(captor.getValue().getEmail()).isEqualTo("john.doe@example.com");
        verify(emailerService).sendEmail(eq("john.doe@example.com"), anyString(), anyString());
    }

    @Test
    void resend_whenUserAlreadyVerified_sendsNothing() {
        User user = UserTestBuilder.aUser().build();
        user.setEmailVerified(true);
        when(userFinder.findByEmailAndDeletedAtIsNull("john.doe@example.com")).thenReturn(Optional.of(user));

        emailVerificationTokenService.resend("john.doe@example.com");

        verifyNoInteractions(emailVerificationTokenRepository, emailerService);
    }

    @Test
    void resend_whenNoUser_sendsNothingAndDoesNotThrow() {
        when(userFinder.findByEmailAndDeletedAtIsNull("nobody@example.com")).thenReturn(Optional.empty());

        emailVerificationTokenService.resend("nobody@example.com");

        verifyNoInteractions(emailVerificationTokenRepository, emailerService);
    }

    @Test
    void resend_afterThreeAttempts_throws429WithoutLookingUpUser() {
        when(userFinder.findByEmailAndDeletedAtIsNull("nobody@example.com")).thenReturn(Optional.empty());

        for (int i = 0; i < 3; i++) {
            emailVerificationTokenService.resend("nobody@example.com");
        }

        // Differently-cased email still counts against the same limit
        assertThatThrownBy(() -> emailVerificationTokenService.resend("Nobody@Example.com"))
                .isInstanceOf(TooManyRequestsException.class);

        verify(userFinder, times(3)).findByEmailAndDeletedAtIsNull("nobody@example.com");
    }

    // verify

    @Test
    void verify_whenFirstVerification_setsEmailMarksVerifiedAndSendsWelcome() {
        User user = UserTestBuilder.aUser().build();
        EmailVerificationToken token = buildToken(user, user.getEmail());

        when(passwordResetTokenService.hashToken(RAW_TOKEN)).thenReturn(HASHED_TOKEN);
        when(emailVerificationTokenRepository.findByToken(HASHED_TOKEN)).thenReturn(Optional.of(token));
        when(userFinder.findByEmail(user.getEmail())).thenReturn(Optional.of(user));

        emailVerificationTokenService.verify(RAW_TOKEN);

        assertThat(user.isEmailVerified()).isTrue();
        assertThat(user.getEmail()).isEqualTo("john.doe@example.com");
        assertThat(token.isUsed()).isTrue();
        verify(notificationService).handleWelcomeNotification(user);
    }

    @Test
    void verify_whenEmailChangeOnVerifiedUser_updatesEmailWithoutWelcome() {
        User user = UserTestBuilder.aUser().build();
        user.setEmailVerified(true);
        EmailVerificationToken token = buildToken(user, "new.email@example.com");

        when(passwordResetTokenService.hashToken(RAW_TOKEN)).thenReturn(HASHED_TOKEN);
        when(emailVerificationTokenRepository.findByToken(HASHED_TOKEN)).thenReturn(Optional.of(token));
        when(userFinder.findByEmail("new.email@example.com")).thenReturn(Optional.empty());

        emailVerificationTokenService.verify(RAW_TOKEN);

        assertThat(user.getEmail()).isEqualTo("new.email@example.com");
        assertThat(user.isEmailVerified()).isTrue();
        assertThat(token.isUsed()).isTrue();
        verifyNoInteractions(notificationService);
    }

    @Test
    void verify_whenEmailTakenByAnotherUser_throws409AndChangesNothing() {
        User user = UserTestBuilder.aUser().build();
        user.setEmailVerified(true);
        User other = UserTestBuilder.aUser().withId(3L).withEmail("new.email@example.com").build();
        EmailVerificationToken token = buildToken(user, "new.email@example.com");

        when(passwordResetTokenService.hashToken(RAW_TOKEN)).thenReturn(HASHED_TOKEN);
        when(emailVerificationTokenRepository.findByToken(HASHED_TOKEN)).thenReturn(Optional.of(token));
        when(userFinder.findByEmail("new.email@example.com")).thenReturn(Optional.of(other));

        assertThatThrownBy(() -> emailVerificationTokenService.verify(RAW_TOKEN))
                .isInstanceOf(ConflictException.class);

        assertThat(user.getEmail()).isEqualTo("john.doe@example.com");
        assertThat(token.isUsed()).isFalse();
        verifyNoInteractions(notificationService);
    }

    @Test
    void verify_whenTokenNotFound_throwsInvalidToken() {
        when(passwordResetTokenService.hashToken(RAW_TOKEN)).thenReturn(HASHED_TOKEN);
        when(emailVerificationTokenRepository.findByToken(HASHED_TOKEN)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> emailVerificationTokenService.verify(RAW_TOKEN))
                .isInstanceOf(InvalidTokenException.class);

        verifyNoInteractions(userFinder, notificationService);
    }

    @Test
    void verify_whenTokenUsed_throwsInvalidToken() {
        User user = UserTestBuilder.aUser().build();
        EmailVerificationToken token = buildToken(user, user.getEmail());
        token.setUsed(true);

        when(passwordResetTokenService.hashToken(RAW_TOKEN)).thenReturn(HASHED_TOKEN);
        when(emailVerificationTokenRepository.findByToken(HASHED_TOKEN)).thenReturn(Optional.of(token));

        assertThatThrownBy(() -> emailVerificationTokenService.verify(RAW_TOKEN))
                .isInstanceOf(InvalidTokenException.class);

        assertThat(user.isEmailVerified()).isFalse();
        verifyNoInteractions(notificationService);
    }

    @Test
    void verify_whenTokenExpired_throwsInvalidToken() {
        User user = UserTestBuilder.aUser().build();
        EmailVerificationToken token = buildToken(user, user.getEmail());
        token.setExpiresAt(Instant.now().minus(1, ChronoUnit.MINUTES));

        when(passwordResetTokenService.hashToken(RAW_TOKEN)).thenReturn(HASHED_TOKEN);
        when(emailVerificationTokenRepository.findByToken(HASHED_TOKEN)).thenReturn(Optional.of(token));

        assertThatThrownBy(() -> emailVerificationTokenService.verify(RAW_TOKEN))
                .isInstanceOf(InvalidTokenException.class);

        assertThat(user.isEmailVerified()).isFalse();
        assertThat(token.isUsed()).isFalse();
    }

    @Test
    void verify_whenUserDeleted_throwsInvalidToken() {
        User user = UserTestBuilder.aUser().build();
        user.setDeletedAt(Instant.now());
        EmailVerificationToken token = buildToken(user, user.getEmail());

        when(passwordResetTokenService.hashToken(RAW_TOKEN)).thenReturn(HASHED_TOKEN);
        when(emailVerificationTokenRepository.findByToken(HASHED_TOKEN)).thenReturn(Optional.of(token));

        assertThatThrownBy(() -> emailVerificationTokenService.verify(RAW_TOKEN))
                .isInstanceOf(InvalidTokenException.class);

        assertThat(user.isEmailVerified()).isFalse();
        verifyNoInteractions(notificationService);
    }
}
