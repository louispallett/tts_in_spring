package com.example.tts_in_spring.tournament_contact;

import com.example.tts_in_spring.player_details.PlayerDetails;
import com.example.tts_in_spring.player_details.PlayerDetailsRepository;
import com.example.tts_in_spring.tournament.Stage;
import com.example.tts_in_spring.tournament.Tournament;
import com.example.tts_in_spring.tournament.TournamentRepository;
import com.example.tts_in_spring.user.BuildUser;
import com.example.tts_in_spring.user.User;
import com.example.tts_in_spring.user.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
class TournamentContactRepositoryTest {
    @Autowired
    private TournamentContactRepository tournamentContactRepository;

    @Autowired
    private TournamentRepository tournamentRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PlayerDetailsRepository playerDetailsRepository;

    private User saveUser(String email) {
        User user = BuildUser.buildUser();
        user.setEmail(email);
        return userRepository.save(user);
    }

    private Tournament saveTournament(User host, String code) {
        Tournament tournament = new Tournament();
        tournament.setName("Test");
        tournament.setStage(Stage.REGISTRATION);
        tournament.setHost(host);
        tournament.setCode(code);
        tournament.setShowMobile(true);
        return tournamentRepository.save(tournament);
    }

    private TournamentContact saveContact(User user, Tournament tournament) {
        PlayerDetails playerDetails = new PlayerDetails();
        playerDetails.setMale(true);
        playerDetails.setUser(user);
        playerDetails.setTournament(tournament);
        playerDetailsRepository.save(playerDetails);

        TournamentContact contact = new TournamentContact();
        contact.setMobCode("+44");
        contact.setMobile("1234567890");
        contact.setPlayerDetails(playerDetails);
        return tournamentContactRepository.save(contact);
    }

    @Test
    void deleteAllByTournamentIdAndUserIdIn_deletesOnlyListedUsersInThatTournament() {
        User host = saveUser("host@example.com");
        User leaving = saveUser("leaving@example.com");
        User staying = saveUser("staying@example.com");
        Tournament tournament = saveTournament(host, "abc123");
        Tournament otherTournament = saveTournament(host, "def456");

        TournamentContact leavingContact = saveContact(leaving, tournament);
        TournamentContact stayingContact = saveContact(staying, tournament);
        TournamentContact leavingOtherTournamentContact = saveContact(leaving, otherTournament);

        int deleted = tournamentContactRepository.deleteAllByTournamentIdAndUserIdIn(tournament.getId(), List.of(leaving.getId()));

        assertThat(deleted).isEqualTo(1);
        assertThat(tournamentContactRepository.findById(leavingContact.getId())).isEmpty();
        assertThat(tournamentContactRepository.findById(stayingContact.getId())).isPresent();
        assertThat(tournamentContactRepository.findById(leavingOtherTournamentContact.getId())).isPresent();
    }
}
