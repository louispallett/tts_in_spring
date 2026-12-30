package com.example.tts_in_spring.workflow;

import com.example.tts_in_spring.category.Category;
import com.example.tts_in_spring.category.CategoryService;
import com.example.tts_in_spring.category.CategoryType;
import com.example.tts_in_spring.exception.ForbiddenException;
import com.example.tts_in_spring.exception.IllegalStageException;
import com.example.tts_in_spring.match.Match;
import com.example.tts_in_spring.match.MatchService;
import com.example.tts_in_spring.match.dto.MatchResponse;
import com.example.tts_in_spring.observer.Observer;
import com.example.tts_in_spring.participant.ParticipantService;
import com.example.tts_in_spring.player.Player;
import com.example.tts_in_spring.player.PlayerService;
import com.example.tts_in_spring.player.PlayerStatus;
import com.example.tts_in_spring.tournament.Stage;
import com.example.tts_in_spring.user.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TournamentPageWorkflowTest extends WorkflowTestBase {
    @Autowired
    private MatchService matchService;

    @Autowired
    private CategoryService categoryService;

    @Autowired
    private PlayerService playerService;

    @Autowired
    private ParticipantService participantService;

    private Long tournamentId;
    private Long doublesId;
    private Long singlesId;
    private Long playerId;
    private Long teamId;
    private Long matchId;
    private Long participantId;

    private Long host;
    private Long player;
    private Long observer;
    private Long outsider;

    @BeforeEach
    void setUp() {
        Category doubles = createCategory(CategoryType.MEN_DOUBLES, Stage.DRAW);
        List<Player> players = addPlayers(doubles, 8);
        List<Long> ids = players.stream().map(Player::getId).toList();

        Category singles = new Category();
        singles.setCategoryType(CategoryType.MEN_SINGLES);
        singles.setTournament(doubles.getTournament());
        em.persist(singles);
        for (Player doublesPlayer : players.subList(0, 4)) {
            Player singlesPlayer = new Player();
            singlesPlayer.setPlayerDetails(doublesPlayer.getPlayerDetails());
            singlesPlayer.setCategory(singles);
            em.persist(singlesPlayer);
        }

        User observingUser = createUser("Observer");
        Observer observerEntity = new Observer();
        observerEntity.setUser(observingUser);
        observerEntity.setTournament(doubles.getTournament());
        em.persist(observerEntity);

        tournamentId = doubles.getTournament().getId();
        doublesId = doubles.getId();
        singlesId = singles.getId();
        host = doubles.getTournament().getHost().getId();
        observer = observingUser.getId();
        outsider = createUser("Outsider").getId();
        flushAndClear();

        saveTeams(doublesId, List.of(
                List.of(ids.get(0), ids.get(7)),
                List.of(ids.get(1), ids.get(6)),
                List.of(ids.get(2), ids.get(5)),
                List.of(ids.get(3), ids.get(4))
        ));
        generateMatches(doublesId);
        generateMatches(singlesId);

        playerId = ids.getFirst();
        player = userId(playerId);
        teamId = find(Player.class, playerId).getTeam().getId();

        Match match = matchOf(doublesId, "1", "P1");
        matchId = match.getId();
        participantId = match.getParticipants().getFirst().getId();
        flushAndClear();
    }

    @ParameterizedTest
    @EnumSource(Stage.class)
    void playersSeeTheirOwnCategoriesAtEveryStage(Stage stage) {
        setStage(doublesId, stage);

        assertThat(playerService.getUserPlayersByTournament(tournamentId, player))
                .extracting(p -> p.category().name())
                .containsExactlyInAnyOrder("Men's Doubles", "Men's Singles");
        assertThat(playerService.getUserPlayersByTournament(tournamentId, observer)).isEmpty();
        assertThat(playerService.getUserPlayersByTournament(tournamentId, outsider)).isEmpty();
    }

    @Test
    void playersSeeWhetherTheyAreInReserve() {
        find(Player.class, playerId).setStatus(PlayerStatus.RESERVE);
        flushAndClear();

        assertThat(playerService.getUserPlayersByTournament(tournamentId, player))
                .filteredOn(p -> p.id().equals(playerId))
                .singleElement()
                .satisfies(p -> assertThat(p.status()).isEqualTo(PlayerStatus.RESERVE));
    }

    @ParameterizedTest
    @EnumSource(value = Stage.class, names = {"PLAY", "FINISHED"}, mode = EnumSource.Mode.EXCLUDE)
    void beforePlay_teamsMatchesAndBracketsAreRefused(Stage stage) {
        setStage(doublesId, stage);

        assertThatThrownBy(() -> teamService.getUserTeamsByTournament(tournamentId, player)).isInstanceOf(IllegalStageException.class);
        assertThatThrownBy(() -> matchService.getUserMatchesByTournament(tournamentId, player)).isInstanceOf(IllegalStageException.class);
        assertThatThrownBy(() -> matchService.getByTournament(tournamentId, player)).isInstanceOf(IllegalStageException.class);
        assertThatThrownBy(() -> matchService.getByTournament(tournamentId, observer)).isInstanceOf(IllegalStageException.class);
        assertThat(matchService.getByTournament(tournamentId, host)).hasSize(6);
    }

    @ParameterizedTest
    @EnumSource(value = Stage.class, names = {"PLAY", "FINISHED"})
    void fromPlay_playersSeeTheirTeamsAndMatches(Stage stage) {
        setStage(doublesId, stage);

        assertThat(teamService.getUserTeamsByTournament(tournamentId, player)).singleElement()
                .satisfies(team -> assertThat(team.id()).isEqualTo(teamId));
        assertThat(matchService.getUserMatchesByTournament(tournamentId, player))
                .extracting(match -> match.category().name())
                .containsExactlyInAnyOrder("Men's Doubles", "Men's Singles");
    }

    @ParameterizedTest
    @EnumSource(value = Stage.class, names = {"PLAY", "FINISHED"})
    void fromPlay_everyoneInTheTournamentSeesEveryBracket(Stage stage) {
        setStage(doublesId, stage);

        for (Long user : List.of(host, player, observer)) {
            List<MatchResponse> matches = matchService.getByTournament(tournamentId, user);

            assertThat(matches).extracting(match -> match.category().id())
                    .containsExactlyInAnyOrder(doublesId, doublesId, doublesId, singlesId, singlesId, singlesId);
            assertThat(matches).filteredOn(match -> match.nextMatch() == null).hasSize(2);
            assertThat(matches).filteredOn(match -> match.tournamentRoundText().equals("1")).hasSize(4)
                    .allSatisfy(match -> assertThat(match.participants()).hasSize(2)
                            .allSatisfy(participant -> assertThat(participant.name()).startsWith("P")));
        }

        assertThatThrownBy(() -> matchService.getByTournament(tournamentId, outsider)).isInstanceOf(ForbiddenException.class);
    }

    @ParameterizedTest
    @EnumSource(value = Stage.class, names = {"DRAW", "PLAY"})
    void categoryPagesAndSingleItemsAreOnlyForTheHost(Stage stage) {
        setStage(doublesId, stage);

        assertThat(categoryService.getById(doublesId, host).teams()).hasSize(4);
        assertThat(matchService.getByCategory(doublesId, host)).hasSize(3);
        assertThat(matchService.getById(matchId, host).id()).isEqualTo(matchId);
        assertThat(teamService.getById(teamId, host).id()).isEqualTo(teamId);
        assertThat(playerService.getById(playerId, host).id()).isEqualTo(playerId);
        assertThat(participantService.getParticipantById(participantId, host).id()).isEqualTo(participantId);

        for (Long user : List.of(player, observer, outsider)) {
            assertThatThrownBy(() -> categoryService.getById(doublesId, user)).isInstanceOf(ForbiddenException.class);
            assertThatThrownBy(() -> matchService.getByCategory(doublesId, user)).isInstanceOf(ForbiddenException.class);
            assertThatThrownBy(() -> matchService.getById(matchId, user)).isInstanceOf(ForbiddenException.class);
            assertThatThrownBy(() -> teamService.getById(teamId, user)).isInstanceOf(ForbiddenException.class);
            assertThatThrownBy(() -> playerService.getById(playerId, user)).isInstanceOf(ForbiddenException.class);
            assertThatThrownBy(() -> participantService.getParticipantById(participantId, user)).isInstanceOf(ForbiddenException.class);
        }
    }
}
