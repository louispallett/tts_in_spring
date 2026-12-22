package com.example.tts_in_spring.player_details;

import com.example.tts_in_spring.tournament.Stage;
import com.example.tts_in_spring.tournament.Tournament;
import com.example.tts_in_spring.tournament.TournamentRepository;
import com.example.tts_in_spring.user.BuildUser;
import com.example.tts_in_spring.user.User;
import com.example.tts_in_spring.user.UserRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.dao.DataIntegrityViolationException;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DataJpaTest
class PlayerDetailsRepositoryTest {
    @Autowired
    private PlayerDetailsRepository playerDetailsRepository;

    @Autowired
    private TournamentRepository tournamentRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private EntityManager entityManager;

    private User alice;
    private User bob;
    private Tournament registration;
    private Tournament registrationClosed;
    private Tournament play;

    @BeforeEach
    void setUp() {
        User host = saveUser("host@example.com");
        alice = saveUser("alice@example.com");
        bob = saveUser("bob@example.com");

        registration = saveTournament(host, "REG001", Stage.REGISTRATION);
        registrationClosed = saveTournament(host, "CLS001", Stage.REGISTRATION_CLOSED);
        play = saveTournament(host, "PLY001", Stage.PLAY);
    }

    private User saveUser(String email) {
        User user = BuildUser.buildUser();
        user.setEmail(email);
        return userRepository.save(user);
    }

    private Tournament saveTournament(User host, String code, Stage stage) {
        Tournament tournament = new Tournament();
        tournament.setName("Test " + code);
        tournament.setStage(stage);
        tournament.setHost(host);
        tournament.setCode(code);
        tournament.setShowMobile(true);
        return tournamentRepository.save(tournament);
    }

    private PlayerDetails playerDetails(User user, Tournament tournament) {
        PlayerDetails playerDetails = new PlayerDetails();
        playerDetails.setMale(true);
        playerDetails.setUser(user);
        playerDetails.setTournament(tournament);
        return playerDetails;
    }

    private PlayerDetails savePlayerDetails(User user, Tournament tournament) {
        return playerDetailsRepository.save(playerDetails(user, tournament));
    }

    @Test
    void save_persistsAllFields() {
        PlayerDetails playerDetails = playerDetails(alice, registration);
        playerDetails.setMale(false);
        playerDetails.setSeeded(true);
        playerDetails.setRank(3);
        Long id = playerDetailsRepository.save(playerDetails).getId();

        entityManager.flush();
        entityManager.clear();

        PlayerDetails loaded = playerDetailsRepository.findById(id).orElseThrow();

        assertThat(loaded.isMale()).isFalse();
        assertThat(loaded.isSeeded()).isTrue();
        assertThat(loaded.getRank()).isEqualTo(3);
        assertThat(loaded.getUser().getId()).isEqualTo(alice.getId());
        assertThat(loaded.getTournament().getId()).isEqualTo(registration.getId());
    }

    @Test
    void save_withoutUserOrTournament_throws() {
        assertThatThrownBy(() -> playerDetailsRepository.saveAndFlush(new PlayerDetails()))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void save_whenUserAlreadyHasDetailsInTournament_throws() {
        savePlayerDetails(alice, registration);

        assertThatThrownBy(() -> playerDetailsRepository.saveAndFlush(playerDetails(alice, registration)))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void save_sameUserInAnotherTournament_isAllowed() {
        savePlayerDetails(alice, registration);
        savePlayerDetails(alice, registrationClosed);

        entityManager.flush();

        assertThat(playerDetailsRepository.count()).isEqualTo(2);
    }

    @Test
    void findByUserIdAndTournamentId_returnsTheUsersDetailsInThatTournament() {
        PlayerDetails aliceInRegistration = savePlayerDetails(alice, registration);
        savePlayerDetails(alice, registrationClosed);
        savePlayerDetails(bob, registration);

        assertThat(playerDetailsRepository.findByUserIdAndTournamentId(alice.getId(), registration.getId()))
                .contains(aliceInRegistration);
    }

    @Test
    void findByUserIdAndTournamentId_whenUserNotInTournament_returnsEmpty() {
        savePlayerDetails(alice, registrationClosed);

        assertThat(playerDetailsRepository.findByUserIdAndTournamentId(alice.getId(), registration.getId()))
                .isEmpty();
    }

    @Test
    void deleteAllByTournamentIdAndUserIdIn_deletesOnlyThoseUsersInThatTournament() {
        PlayerDetails aliceInRegistration = savePlayerDetails(alice, registration);
        PlayerDetails bobInRegistration = savePlayerDetails(bob, registration);
        PlayerDetails aliceInRegistrationClosed = savePlayerDetails(alice, registrationClosed);

        int deleted = playerDetailsRepository.deleteAllByTournamentIdAndUserIdIn(
                registration.getId(), List.of(alice.getId())
        );

        assertThat(deleted).isEqualTo(1);
        assertThat(playerDetailsRepository.findById(aliceInRegistration.getId())).isEmpty();
        assertThat(playerDetailsRepository.findById(bobInRegistration.getId())).isPresent();
        assertThat(playerDetailsRepository.findById(aliceInRegistrationClosed.getId())).isPresent();
    }

    @Test
    void deleteAllByUserIdAndTournamentStageIn_deletesOnlyTheUsersDetailsAtThoseStages() {
        PlayerDetails aliceInRegistration = savePlayerDetails(alice, registration);
        PlayerDetails aliceInRegistrationClosed = savePlayerDetails(alice, registrationClosed);
        PlayerDetails aliceInPlay = savePlayerDetails(alice, play);
        PlayerDetails bobInRegistration = savePlayerDetails(bob, registration);

        int deleted = playerDetailsRepository.deleteAllByUserIdAndTournamentStageIn(
                alice.getId(), List.of(Stage.REGISTRATION, Stage.REGISTRATION_CLOSED)
        );

        assertThat(deleted).isEqualTo(2);
        assertThat(playerDetailsRepository.findById(aliceInRegistration.getId())).isEmpty();
        assertThat(playerDetailsRepository.findById(aliceInRegistrationClosed.getId())).isEmpty();
        assertThat(playerDetailsRepository.findById(aliceInPlay.getId())).isPresent();
        assertThat(playerDetailsRepository.findById(bobInRegistration.getId())).isPresent();
    }
}
