package com.example.tts_in_spring.user;

import com.example.tts_in_spring.config.CompromisedPasswordService;
import com.example.tts_in_spring.email_verification_token.EmailVerificationTokenService;
import com.example.tts_in_spring.exception.ConflictException;
import com.example.tts_in_spring.exception.GenericBadRequestException;
import com.example.tts_in_spring.exception.HostingActiveTournamentsException;
import com.example.tts_in_spring.exception.TooManyRequestsException;
import com.example.tts_in_spring.observer.ObserverRepository;
import com.example.tts_in_spring.password_reset_token.PasswordResetTokenRepository;
import com.example.tts_in_spring.player.PlayerRepository;
import com.example.tts_in_spring.security.AttemptLimiter;
import com.example.tts_in_spring.tournament.Stage;
import com.example.tts_in_spring.tournament.Tournament;
import com.example.tts_in_spring.tournament.TournamentMapper;
import com.example.tts_in_spring.tournament.TournamentRepository;
import com.example.tts_in_spring.player_details.PlayerDetailsService;
import com.example.tts_in_spring.tournament_contact.TournamentContactService;
import com.example.tts_in_spring.user.dto.*;
import lombok.RequiredArgsConstructor;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class UserService {
    private final UserRepository userRepository;
    private final BCryptPasswordEncoder passwordEncoder;
    private final UserMapper userMapper;
    private final UserFinder userFinder;
    private final CompromisedPasswordService compromisedPasswordService;
    private final TournamentContactService tournamentContactService;
    private final PlayerDetailsService playerDetailsService;
    private final PasswordResetTokenRepository passwordResetTokenRepository;
    private final TournamentRepository tournamentRepository;
    private final TournamentMapper tournamentMapper;
    private final PlayerRepository playerRepository;
    private final ObserverRepository observerRepository;
    private final EmailVerificationTokenService emailVerificationTokenService;
    private final AttemptLimiter signUpLimiter = new AttemptLimiter(10, Duration.ofHours(1));

    @Transactional(readOnly = true)
    public List<UserResponse> getAll() {
        return userRepository.findAll()
                .stream()
                .map(userMapper::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public UserResponse getById(Long id) {
        User user = userFinder.getUserOrThrow(id);
        return userMapper.toResponse(user);
    }

    @Transactional
    public UserResponseLite create(UserRequest request, String clientIp) {
        if (!signUpLimiter.tryAttempt(clientIp)) {
            throw new TooManyRequestsException("Too many sign-up attempts. Please try again later.");
        }

        String email = request.email().trim().toLowerCase(Locale.ROOT);

        if (userRepository.findByEmail(email).isPresent()) {
            throw new ConflictException("Email " + email + " is already registered");
        }

        if (compromisedPasswordService.isCompromised(request.password())) {
            throw new GenericBadRequestException(
                    "The provided password has appeared in a data breach. We ran your password against a well-known list of exposed " +
                            "passwords, which cyber criminals will often use when attempting to gain access to accounts, and the password " +
                            "you provided showed up. Please choose a different password."
            );
        }

        String hashedPassword = passwordEncoder.encode(request.password());
        User newUser = userMapper.toEntity(new UserRequest(
                request.firstName().trim(),
                request.lastName().trim(),
                email,
                hashedPassword
        ));

        newUser.setEmail(email);
        newUser.setPassword(hashedPassword);

        User savedUser = userRepository.save(newUser);
        emailVerificationTokenService.send(savedUser, email);
        return userMapper.toResponseLite(savedUser);
    }

    @Transactional
    public UserResponseLite updateDetails(Long id, UserUpdateRequest request) {
        User existingUser = userFinder.getUserOrThrow(id);

        String email = request.email().trim().toLowerCase(Locale.ROOT);
        if (
                !email.equals(existingUser.getEmail()) &&
                userRepository.findByEmail(email).isPresent()
        ) {
            throw new ConflictException("Email " + email + " is already registered");
        }

        boolean emailChanged = !email.equals(existingUser.getEmail());
        userMapper.updateEntity(new UserUpdateRequest(
                request.firstName().trim(), request.lastName().trim(), existingUser.getEmail()
        ), existingUser);
        if (emailChanged) emailVerificationTokenService.send(existingUser, email);

        User savedUser = userRepository.save(existingUser);
        return userMapper.toResponseLite(savedUser);
    }

    @Transactional
    public UserResponseLite updateEmailPreferences(Long id, UserEmailPreferencesRequest request) {
        User user = userFinder.getUserOrThrow(id);

        userMapper.updateEmailPreferencesEntity(request, user);
        return userMapper.toResponseLite(user);
    }

    @Transactional
    public UserResponseLite updatePassword(Long id, UserUpdatePasswordRequest request) {
        if (!request.newPassword().equals(request.confirmNewPassword())) {
            throw new GenericBadRequestException("New password and confirmed password do not match");
        }

        User existingUser = userFinder.getUserOrThrow(id);

        if (!passwordEncoder.matches(request.currentPassword(), existingUser.getPassword())) {
            throw new GenericBadRequestException("Current password incorrect");
        }

        if (compromisedPasswordService.isCompromised(request.newPassword())) {
            throw new GenericBadRequestException("The provided password has appeared in a data breach. We ran your password against a well-known list of exposed passwords, which cyber criminals will often use when attempting to gain access to accounts, and the password you provided showed up. Please choose a different password.");
        }

        existingUser.setPassword(passwordEncoder.encode(request.newPassword()));
        existingUser.invalidateSessions();

        User savedUser = userRepository.save(existingUser);
        return userMapper.toResponseLite(savedUser);
    }

    // Delete User route wipes user personal data from database whilst maintaining their row. This is critical to maintain
    // things like tournament and match results.
    @Transactional
    public void delete(DeleteRequest request, Long id) {
        User user = userFinder.getUserByIdWithPasswordOrThrow(id, request.password());

        List<Tournament> activeHosted = tournamentRepository.findByHostIdAndStageNot(id, Stage.FINISHED);
        if (!activeHosted.isEmpty()) {
            throw new HostingActiveTournamentsException(
                    activeHosted.stream().map(tournamentMapper::toResponseLite).toList()
            );
        }

        // Withdraw from tournaments still in REGISTRATION, where no teams or matches depend on the player yet.
        playerRepository.deleteAll(playerRepository.findByPlayerDetails_User_IdAndPlayerDetails_Tournament_Stage(id, Stage.REGISTRATION));
        playerRepository.deleteAll(playerRepository.findByPlayerDetails_User_IdAndPlayerDetails_Tournament_Stage(id, Stage.REGISTRATION_CLOSED));
        observerRepository.deleteAll(observerRepository.findByUserId(id));

        tournamentContactService.deleteAllByUser(id);
        // PlayerDetails for the tournaments withdrawn from above. Those in later stages are kept with the (anonymised)
        // user, as their players are. After the contacts, which reference PlayerDetails.
        playerDetailsService.deleteAllByUserAndStages(id, List.of(Stage.REGISTRATION, Stage.REGISTRATION_CLOSED));

        user.setDeletedAt(Instant.now());

        user.setFirstName("Deleted");
        user.setLastName("User");
        user.setEmail(UUID.randomUUID() + "@deleted.local");
        user.setPassword("");
        user.invalidateSessions();
        passwordResetTokenRepository.invalidateAllForUser(user.getId());

        userRepository.save(user);
    }
}
