package com.example.tts_in_spring.user;

import com.example.tts_in_spring.config.CompromisedPasswordService;
import com.example.tts_in_spring.email_verification_token.EmailVerificationTokenService;
import com.example.tts_in_spring.exception.ConflictException;
import com.example.tts_in_spring.exception.GenericBadRequestException;
import com.example.tts_in_spring.exception.HostingActiveTournamentsException;
import com.example.tts_in_spring.exception.TooManyRequestsException;
import com.example.tts_in_spring.notification.NotificationService;
import com.example.tts_in_spring.observer.Observer;
import com.example.tts_in_spring.observer.ObserverRepository;
import com.example.tts_in_spring.password_reset_token.PasswordResetTokenRepository;
import com.example.tts_in_spring.player.Player;
import com.example.tts_in_spring.player.PlayerRepository;
import com.example.tts_in_spring.player.PlayerTestBuilder;
import com.example.tts_in_spring.tournament.Stage;
import com.example.tts_in_spring.tournament.Tournament;
import com.example.tts_in_spring.tournament.TournamentMapper;
import com.example.tts_in_spring.tournament.TournamentRepository;
import com.example.tts_in_spring.tournament.TournamentTestBuilder;
import com.example.tts_in_spring.tournament.dto.TournamentResponseLite;
import com.example.tts_in_spring.player_details.PlayerDetailsService;
import com.example.tts_in_spring.tournament_contact.TournamentContactService;
import com.example.tts_in_spring.user.dto.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class UserServiceTest {
    private static final String CLIENT_IP = "203.0.113.1";

    @Mock
    private UserRepository userRepository;

    @Mock
    private UserMapper userMapper;

    @Mock
    private BCryptPasswordEncoder passwordEncoder;

    @Mock
    private UserFinder userFinder;

    @Mock
    private NotificationService notificationService;

    @Mock
    private CompromisedPasswordService compromisedPasswordService;

    @Mock
    private EmailVerificationTokenService emailVerificationTokenService;

    @Mock
    private TournamentContactService tournamentContactService;

    @Mock
    private PlayerDetailsService playerDetailsService;

    @Mock
    private PasswordResetTokenRepository passwordResetTokenRepository;

    @Mock
    private TournamentRepository tournamentRepository;

    @Mock
    private TournamentMapper tournamentMapper;

    @Mock
    private PlayerRepository playerRepository;

    @Mock
    private ObserverRepository observerRepository;

    @InjectMocks
    private UserService userService;

    private UserResponse buildUserResponse() {
        return new UserResponse(
                1L,
                "John",
                "Doe",
                "john.doe@example.com",
                true,
                Role.USER
        );
    }

    private UserRequest buildUserRequest() {
        return new UserRequest(
            " John ",
            " Doe ",
            "john.doe@example.com",
            "Hello123!"
        );
    }

    @Test
    void getAll_returnsMappedList() {
        User user = UserTestBuilder.aUser().build();
        UserResponse response = buildUserResponse();

        when(userRepository.findAll()).thenReturn(List.of(user));
        when(userMapper.toResponse(user)).thenReturn(response);

        List<UserResponse> result = userService.getAll();

        assertThat(result).containsExactly(response);
    }

    @Test
    void getAll_whenEmpty_returnsEmptyList() {
        when(userRepository.findAll()).thenReturn(List.of());

        assertThat(userService.getAll()).isEmpty();
    }

    @Test
    void getById_whenFound_returnsMappedResponse() {
        User user = UserTestBuilder.aUser().build();
        UserResponse response = buildUserResponse();

        when(userFinder.getUserOrThrow(user.getId())).thenReturn(user);
        when(userMapper.toResponse(user)).thenReturn(response);

        assertThat(userService.getById(1L)).isEqualTo(response);
    }

    @Test
    void create_whenEmailFree_savesAndReturnsMappedLite() {
        UserRequest request = buildUserRequest();
        User saved = UserTestBuilder.aUser().build();
        UserResponseLite lite = new UserResponseLite(1L, "John", "Doe");
        User mappedUser = UserTestBuilder.aUser().build();

        when(userRepository.findByEmail("john.doe@example.com")).thenReturn(Optional.empty());
        when(passwordEncoder.encode(saved.getPassword())).thenReturn("hashed_password");
        when(userRepository.save(any(User.class))).thenReturn(saved);
        when(userMapper.toResponseLite(saved)).thenReturn(lite);
        // The service trims names, normalises the email and hashes the password before mapping
        when(userMapper.toEntity(new UserRequest("John", "Doe", "john.doe@example.com", "hashed_password")))
                .thenReturn(mappedUser);


        assertThat(userService.create(request, CLIENT_IP)).isEqualTo(lite);

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(captor.capture());
        assertThat(captor.getValue().getPassword()).isEqualTo("hashed_password");
        assertThat(captor.getValue().getEmail()).isEqualTo("john.doe@example.com");
        verify(passwordEncoder).encode("Hello123!");
        verify(emailVerificationTokenService).send(saved, "john.doe@example.com");
    }

    @Test
    void create_whenEmailTaken_throws409() {
        UserRequest request = buildUserRequest();
        when(userRepository.findByEmail("john.doe@example.com")).thenReturn(Optional.of(new User()));

        assertThatThrownBy(() -> userService.create(request, CLIENT_IP))
                .isInstanceOf(ConflictException.class);

        verify(userRepository, never()).save(any());
        verifyNoInteractions(emailVerificationTokenService);
    }

    @Test
    void create_whenIpExceedsLimit_throws429() {
        UserRequest request = buildUserRequest();
        when(userRepository.findByEmail("john.doe@example.com")).thenReturn(Optional.of(new User()));

        for (int i = 0; i < 10; i++) {
            assertThatThrownBy(() -> userService.create(request, CLIENT_IP))
                    .isInstanceOf(ConflictException.class);
        }

        assertThatThrownBy(() -> userService.create(request, CLIENT_IP))
                .isInstanceOf(TooManyRequestsException.class);
        verify(userRepository, times(10)).findByEmail("john.doe@example.com");

        // A different IP still has its own allowance
        assertThatThrownBy(() -> userService.create(request, "198.51.100.2"))
                .isInstanceOf(ConflictException.class);
    }

    @Test
    void updateUserDetails_whenUser_savesAndReturnsMappedLite() {
        User user = UserTestBuilder.aUser().build();

        UserUpdateRequest request = new UserUpdateRequest(
            "Simon",
            "Smith",
            "Simon.Smith@example.com"
        );

        User updatedUser = UserTestBuilder.aUser()
                .withFirstName("Simon")
                .withLastName("Smith")
                .withEmail("simon.smith@example.com")
                .build();

        UserResponseLite lite = new UserResponseLite(
                1L,
                "Simon",
                "Smith"
        );

        when(userFinder.getUserOrThrow(user.getId())).thenReturn(user);
        when(userRepository.save(any(User.class))).thenReturn(updatedUser);
        when(userMapper.toResponseLite(updatedUser)).thenReturn(lite);

        UserResponseLite result = userService.updateDetails(1L, request);

        assertThat(result).isEqualTo(lite);

        // The service passes trimmed names to the mapper, but keeps the current email until the new one is verified
        verify(userMapper).updateEntity(
                new UserUpdateRequest("Simon", "Smith", "john.doe@example.com"),
                user
        );
        verify(emailVerificationTokenService).send(user, "simon.smith@example.com");
        verify(userRepository).save(user);
        verify(userRepository).findByEmail("simon.smith@example.com");
        verify(userMapper).toResponseLite(updatedUser);
    }

    @Test
    void updateUserDetails_whenEmailUnchanged_doesNotSendVerification() {
        User user = UserTestBuilder.aUser().build();
        UserUpdateRequest request = new UserUpdateRequest(" Simon ", " Smith ", " John.Doe@example.com ");

        when(userFinder.getUserOrThrow(user.getId())).thenReturn(user);
        when(userRepository.save(user)).thenReturn(user);

        userService.updateDetails(user.getId(), request);

        verify(userMapper).updateEntity(
                new UserUpdateRequest("Simon", "Smith", "john.doe@example.com"),
                user
        );
        verify(userRepository, never()).findByEmail(any());
        verifyNoInteractions(emailVerificationTokenService);
    }

    @Test
    void updateUserDetails_whenNewEmailTaken_throws409AndSendsNoVerification() {
        User user = UserTestBuilder.aUser().build();
        UserUpdateRequest request = new UserUpdateRequest("John", "Doe", "taken@example.com");

        when(userFinder.getUserOrThrow(user.getId())).thenReturn(user);
        when(userRepository.findByEmail("taken@example.com"))
                .thenReturn(Optional.of(UserTestBuilder.aUser().withId(3L).withEmail("taken@example.com").build()));

        assertThatThrownBy(() -> userService.updateDetails(user.getId(), request))
                .isInstanceOf(ConflictException.class);

        verifyNoInteractions(emailVerificationTokenService);
        verify(userRepository, never()).save(any());
    }

    @Test
    void updatePassword_whenCurrentPasswordCorrect_savesAndReturnsMappedLite() {
        User user = UserTestBuilder.aUser().withPassword("hashed_old_password").build();

        UserUpdatePasswordRequest request = new UserUpdatePasswordRequest(
            "Hello123!",
            "NewPassword1!",
            "NewPassword1!"
        );

        UserResponseLite lite = new UserResponseLite(1L, "John", "Doe");

        when(userFinder.getUserOrThrow(user.getId())).thenReturn(user);
        when(passwordEncoder.matches("Hello123!", "hashed_old_password")).thenReturn(true);
        when(passwordEncoder.encode("NewPassword1!")).thenReturn("new_hashed_password");
        when(userRepository.save(any(User.class))).thenReturn(user);
        when(userMapper.toResponseLite(user)).thenReturn(lite);

        assertThat(userService.updatePassword(user.getId(), request)).isEqualTo(lite);

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(captor.capture());
        assertThat(captor.getValue().getPassword()).isEqualTo("new_hashed_password");
    }

    @Test
    void updatePassword_whenCurrentPasswordIncorrect_throws401() {
        User user = UserTestBuilder.aUser().withPassword("hashed_old_password").build();

        UserUpdatePasswordRequest request = new UserUpdatePasswordRequest(
            "WrongPassword!",
            "NewPassword1!",
            "NewPassword1!"
        );

        when(userFinder.getUserOrThrow(user.getId())).thenReturn(user);
        when(passwordEncoder.matches("WrongPassword!", "hashed_old_password")).thenReturn(false);

        assertThatThrownBy(() -> userService.updatePassword(user.getId(), request))
                .isInstanceOf(GenericBadRequestException.class);

        verify(userRepository, never()).save(any());
    }

    @Test
    void updatePassword_whenConfirmationDoesNotMatch_throws400() {
        UserUpdatePasswordRequest request = new UserUpdatePasswordRequest(
            "Hello123!",
            "NewPassword1!",
            "Mismatch1!"
        );

        assertThatThrownBy(() -> userService.updatePassword(1L, request))
                .isInstanceOf(GenericBadRequestException.class);

        verify(userRepository, never()).save(any());
    }

    @Test
    void delete_whenHostingUnfinishedTournaments_throws409WithListAndDeletesNothing() {
        User user = UserTestBuilder.aUser().build();
        DeleteRequest request = new DeleteRequest("Hello123!");
        Tournament active = TournamentTestBuilder.aTournament().withHost(user).build();
        TournamentResponseLite activeLite =
                new TournamentResponseLite(10L, "Test Tournament", Stage.PLAY, false, Instant.now());

        when(userFinder.getUserByIdWithPasswordOrThrow(user.getId(), request.password())).thenReturn(user);
        when(tournamentRepository.findByHostIdAndStageNot(user.getId(), Stage.FINISHED)).thenReturn(List.of(active));
        when(tournamentMapper.toResponseLite(active)).thenReturn(activeLite);

        assertThatThrownBy(() -> userService.delete(request, user.getId()))
                .isInstanceOf(HostingActiveTournamentsException.class)
                .satisfies(ex -> assertThat(((HostingActiveTournamentsException) ex).getTournaments())
                        .containsExactly(activeLite));

        assertThat(user.getDeletedAt()).isNull();
        assertThat(user.getFirstName()).isEqualTo("John");
        verifyNoInteractions(playerRepository, observerRepository, tournamentContactService, playerDetailsService);
        verify(userRepository, never()).save(any());
    }

    @Test
    void delete_whenNoUnfinishedTournaments_withdrawsFromRegistrationAndAnonymises() {
        User user = UserTestBuilder.aUser().build();
        DeleteRequest request = new DeleteRequest("Hello123!");
        List<Player> registrationPlayers = List.of(PlayerTestBuilder.aPlayer().build());
        List<Observer> observers = List.of(new Observer());

        when(userFinder.getUserByIdWithPasswordOrThrow(user.getId(), request.password())).thenReturn(user);
        when(tournamentRepository.findByHostIdAndStageNot(user.getId(), Stage.FINISHED)).thenReturn(List.of());
        when(playerRepository.findByPlayerDetails_User_IdAndPlayerDetails_Tournament_Stage(user.getId(), Stage.REGISTRATION))
                .thenReturn(registrationPlayers);
        when(observerRepository.findByUserId(user.getId())).thenReturn(observers);

        userService.delete(request, user.getId());

        verify(playerRepository).deleteAll(registrationPlayers);
        verify(observerRepository).deleteAll(observers);
        verify(tournamentContactService).deleteAllByUser(user.getId());
        verify(playerDetailsService).deleteAllByUserAndStages(user.getId(), List.of(Stage.REGISTRATION, Stage.REGISTRATION_CLOSED));
        verify(passwordResetTokenRepository).invalidateAllForUser(user.getId());
        verify(userRepository).save(user);
        assertThat(user.getDeletedAt()).isNotNull();
        assertThat(user.getFirstName()).isEqualTo("Deleted");
        assertThat(user.getEmail()).endsWith("@deleted.local");
    }
}
