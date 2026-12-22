package com.example.tts_in_spring.player;

import com.example.tts_in_spring.category.Category;
import com.example.tts_in_spring.category.CategoryRepository;
import com.example.tts_in_spring.category.CategoryType;
import com.example.tts_in_spring.player_details.PlayerDetails;
import com.example.tts_in_spring.team.Team;
import com.example.tts_in_spring.tournament.Stage;
import com.example.tts_in_spring.tournament.Tournament;
import com.example.tts_in_spring.user.BuildUser;
import com.example.tts_in_spring.user.User;
import com.example.tts_in_spring.tournament.TournamentRepository;
import com.example.tts_in_spring.user.UserRepository;
import jakarta.persistence.EntityManager;
import org.hibernate.Hibernate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DataJpaTest
class PlayerRepositoryTest {
    @Autowired
    private PlayerRepository playerRepository;

    @Autowired
    private TournamentRepository tournamentRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private EntityManager entityManager;

    private User user;
    private Category category;
    private PlayerDetails playerDetails;

    @BeforeEach
    void setUp() {
        User host = BuildUser.buildUser();
        user = BuildUser.buildUser();
        user.setFirstName("Simon");
        user.setLastName("Smith");
        user.setEmail("simon.smith@example.com");
        userRepository.save(host);

        Tournament tournament = new Tournament();
        tournament.setName("Test");
        tournament.setStage(Stage.REGISTRATION);
        tournament.setHost(host);
        tournament.setCode("ABC123");
        tournament.setShowMobile(true);

        category = new Category();
        category.setCategoryType(CategoryType.MEN_SINGLES);
        category.setTournament(tournament);

        userRepository.save(user);
        tournamentRepository.save(tournament);
        categoryRepository.save(category);

        playerDetails = new PlayerDetails();
        playerDetails.setMale(true);
        playerDetails.setSeeded(false);
        playerDetails.setRank(3);
        playerDetails.setUser(user);
        playerDetails.setTournament(tournament);
        entityManager.persist(playerDetails);
    }

    @Test
    void save_savesPlayerSuccessfully() {
        Player player = new Player();
        player.setPlayerDetails(playerDetails);
        player.setCategory(category);

       Player saved = playerRepository.save(player);

       assertThat(saved.getId()).isNotNull();
       assertThat(saved.getStatus()).isEqualTo(PlayerStatus.ACTIVE);
       assertThat(saved.getPlayerDetails()).isSameAs(playerDetails);
       assertThat(saved.getPlayerDetails().getUser()).isSameAs(user);
       assertThat(saved.getCategory()).isSameAs(category);
    }

    @Test
    void save_throwsException_whenRequiredFieldsMissing() {
        Player player = new Player();

        assertThatThrownBy(() -> {
            playerRepository.saveAndFlush(player);
        }).isInstanceOf(Exception.class);
    }

    @Test
    void findById_returnsEmpty_whenPlayerDoesNotExist() {
        Optional<Player> result = playerRepository.findById(999L);
        assertThat(result).isEmpty();
    }

    @Test
    void save_persistsRelationships() {
        Player player = new Player();
        player.setPlayerDetails(playerDetails);
        player.setCategory(category);

        Player saved = playerRepository.save(player);

        assertThat(saved.getParticipants()).isEmpty();

    }

    @Test
    void existsByPlayerDetails_User_IdAndPlayerDetails_Tournament_IdAndCategoryIdNot_whenOnlyInExcludedCategory_returnsFalse() {
        Player player = new Player();
        player.setPlayerDetails(playerDetails);
        player.setCategory(category);
        playerRepository.save(player);

        Long tournamentId = category.getTournament().getId();

        assertThat(playerRepository.existsByPlayerDetails_User_IdAndPlayerDetails_Tournament_IdAndCategoryIdNot(
                user.getId(), tournamentId, category.getId())).isFalse();
    }

    @Test
    void existsByPlayerDetails_User_IdAndPlayerDetails_Tournament_IdAndCategoryIdNot_whenAlsoInAnotherCategory_returnsTrue() {
        Category doubles = new Category();
        doubles.setCategoryType(CategoryType.MEN_DOUBLES);
        doubles.setTournament(category.getTournament());
        categoryRepository.save(doubles);

        for (Category c : java.util.List.of(category, doubles)) {
            Player player = new Player();
            player.setPlayerDetails(playerDetails);
            player.setCategory(c);
            playerRepository.save(player);
        }

        Long tournamentId = category.getTournament().getId();

        assertThat(playerRepository.existsByPlayerDetails_User_IdAndPlayerDetails_Tournament_IdAndCategoryIdNot(
                user.getId(), tournamentId, category.getId())).isTrue();
    }

    // PlayerMapper.toResponseLite reads player.getTeam().getId() for teamId. That must come from the player's own
    // team_id column, not a query that loads the team, or a category page would run one query per team.
    @Test
    void readingTeamIdFromLoadedPlayer_doesNotLoadTheTeam() {
        Team team = new Team();
        team.setCategory(category);
        entityManager.persist(team);

        Player player = new Player();
        player.setPlayerDetails(playerDetails);
        player.setCategory(category);
        player.setTeam(team);
        playerRepository.save(player);

        entityManager.flush();
        entityManager.clear();

        Player loaded = playerRepository.findById(player.getId()).orElseThrow();

        assertThat(loaded.getTeam().getId()).isEqualTo(team.getId());
        assertThat(Hibernate.isInitialized(loaded.getTeam())).isFalse();
    }
}
