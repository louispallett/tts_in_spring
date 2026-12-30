package com.example.tts_in_spring.workflow;

import com.example.tts_in_spring.category.Category;
import com.example.tts_in_spring.category.CategoryType;
import com.example.tts_in_spring.exception.ConflictException;
import com.example.tts_in_spring.exception.ForbiddenException;
import com.example.tts_in_spring.exception.GenericBadRequestException;
import com.example.tts_in_spring.exception.IllegalStageException;
import com.example.tts_in_spring.exception.ResourceNotFoundException;
import com.example.tts_in_spring.exception.TeamGenerationException;
import com.example.tts_in_spring.match.Match;
import com.example.tts_in_spring.match.MatchService;
import com.example.tts_in_spring.match.dto.MatchResponse;
import com.example.tts_in_spring.participant.ParticipantAlterationService;
import com.example.tts_in_spring.player.Player;
import com.example.tts_in_spring.player.PlayerReserveService;
import com.example.tts_in_spring.player.PlayerStatus;
import com.example.tts_in_spring.player.dto.PlayerHostResponse;
import com.example.tts_in_spring.player.dto.PlayerSubstituteRequest;
import com.example.tts_in_spring.player.dto.PlayerUpdateStatusRequest;
import com.example.tts_in_spring.team.Team;
import com.example.tts_in_spring.team.TeamStatus;
import com.example.tts_in_spring.tournament.Stage;
import com.example.tts_in_spring.tournament.TournamentStageService;
import com.example.tts_in_spring.tournament.dto.CategoryValidation;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

class ReserveWorkflowTest extends WorkflowTestBase {
    @Autowired
    private PlayerReserveService playerReserveService;

    @Autowired
    private ParticipantAlterationService participantAlterationService;

    @Autowired
    private TournamentStageService tournamentStageService;

    @Autowired
    private MatchService matchService;

    private Long categoryId;
    private List<Long> ids;

    private void setUpCategory(CategoryType type, Stage stage, int players) {
        Category category = createCategory(type, stage);
        ids = new ArrayList<>(addPlayers(category, players).stream().map(Player::getId).toList());
        categoryId = category.getId();
        flushAndClear();
    }

    private Long id(int rank) {
        return ids.get(rank - 1);
    }

    private void updateStatus(Long playerId, PlayerStatus status) {
        playerReserveService.updateStatus(playerId, new PlayerUpdateStatusRequest(status), hostId(categoryId));
        flushAndClear();
    }

    private PlayerHostResponse substitute(Long outgoingId, Long reserveId) {
        PlayerHostResponse response = playerReserveService.substitute(
                outgoingId, new PlayerSubstituteRequest(reserveId), hostId(categoryId)
        );
        flushAndClear();
        return response;
    }

    private void nextStage() {
        tournamentStageService.nextStage(find(Category.class, categoryId).getTournament().getId(), hostId(categoryId));
        flushAndClear();
    }

    private PlayerStatus status(Long playerId) {
        return find(Player.class, playerId).getStatus();
    }

    @Nested
    class ChoosingReserves {
        private CategoryValidation validation() {
            Long tournamentId = find(Category.class, categoryId).getTournament().getId();
            return tournamentStageService.validate(tournamentId, hostId(categoryId)).categories().getFirst();
        }

        @Test
        void anOddDoublesCategoryBecomesValidOnceOnePlayerIsInReserve() {
            setUpCategory(CategoryType.MEN_DOUBLES, Stage.REGISTRATION_CLOSED, 9);
            assertThat(validation().valid()).isFalse();

            updateStatus(id(5), PlayerStatus.RESERVE);

            assertThat(validation().valid()).isTrue();
            assertThat(validation().playerCount()).isEqualTo(8);
            verify(notificationService).handlePlayerStatusNotification(any(Player.class));

            nextStage();
            List<List<PlayerHostResponse>> teams = teamService.generate(categoryId, hostId(categoryId));
            assertThat(teams).hasSize(4);
            assertThat(teams.stream().flatMap(List::stream).map(PlayerHostResponse::id)).hasSize(8).doesNotContain(id(5));
        }

        @Test
        void mixedWithExtraMenBecomesValidOnceTheyAreInReserve() {
            setUpCategory(CategoryType.MIXED_DOUBLES, Stage.REGISTRATION_CLOSED, 8);
            Category category = find(Category.class, categoryId);
            for (int i = 1; i <= 4; i++) addPlayer(category, "W" + i, false, i);
            flushAndClear();

            assertThat(validation().valid()).isFalse();
            assertThat(validation().maleCount() - validation().femaleCount()).isEqualTo(4);

            for (int rank = 5; rank <= 8; rank++) updateStatus(id(rank), PlayerStatus.RESERVE);

            assertThat(validation().valid()).isTrue();
        }

        @Test
        void aReserveIsLeftOutOfTheSinglesDraw() {
            setUpCategory(CategoryType.MEN_SINGLES, Stage.REGISTRATION_CLOSED, 5);
            updateStatus(id(2), PlayerStatus.RESERVE);
            nextStage();
            generateMatches(categoryId);

            assertThat(matches(categoryId, "1").stream().flatMap(match -> names(match).stream()))
                    .containsExactlyInAnyOrder("P1 Test", "P3 Test", "P4 Test", "P5 Test");
        }

        @Test
        void aReserveCannotBePutInATeam() {
            setUpCategory(CategoryType.MEN_DOUBLES, Stage.REGISTRATION_CLOSED, 9);
            updateStatus(id(9), PlayerStatus.RESERVE);
            nextStage();

            assertThatThrownBy(() -> saveTeams(categoryId, List.of(
                    List.of(id(1), id(2)), List.of(id(3), id(4)), List.of(id(5), id(6)), List.of(id(7), id(9))
            ))).isInstanceOf(TeamGenerationException.class);
        }

        @Test
        void aReserveCanBeMadeActiveAgain() {
            setUpCategory(CategoryType.MEN_DOUBLES, Stage.REGISTRATION_CLOSED, 9);
            updateStatus(id(5), PlayerStatus.RESERVE);
            updateStatus(id(5), PlayerStatus.ACTIVE);

            assertThat(status(id(5))).isEqualTo(PlayerStatus.ACTIVE);
        }

        @Test
        void settingTheSameStatusAgainNotifiesNobody() {
            setUpCategory(CategoryType.MEN_DOUBLES, Stage.REGISTRATION_CLOSED, 9);
            updateStatus(id(5), PlayerStatus.ACTIVE);

            verify(notificationService, never()).handlePlayerStatusNotification(any());
        }

        @Test
        void aPlayerCannotBeSetToWithdrawn() {
            setUpCategory(CategoryType.MEN_DOUBLES, Stage.REGISTRATION_CLOSED, 9);

            assertThatThrownBy(() -> updateStatus(id(5), PlayerStatus.WITHDRAWN)).isInstanceOf(GenericBadRequestException.class);
        }

        @Test
        void onlyTheHostCanChangeAStatusAndOnlyInRegistrationClosed() {
            setUpCategory(CategoryType.MEN_DOUBLES, Stage.REGISTRATION_CLOSED, 9);
            var request = new PlayerUpdateStatusRequest(PlayerStatus.RESERVE);

            assertThatThrownBy(() -> playerReserveService.updateStatus(id(5), request, userId(id(5))))
                    .isInstanceOf(ForbiddenException.class);

            setStage(categoryId, Stage.DRAW);
            assertThatThrownBy(() -> updateStatus(id(5), PlayerStatus.RESERVE)).isInstanceOf(IllegalStageException.class);
        }
    }

    // P1 to P4 play, with P5 in reserve. P1 has won their semi-final against P4.
    @Nested
    class SinglesSubstitution {
        private void setUpPlay() {
            setUpCategory(CategoryType.MEN_SINGLES, Stage.REGISTRATION_CLOSED, 5);
            updateStatus(id(5), PlayerStatus.RESERVE);
            nextStage();
            generateMatches(categoryId);
            nextStage();
            submitWin(categoryId, "1", "P1");
        }

        @Test
        void theReservePlaysTheNextMatchAndOldResultsStay() {
            setUpPlay();

            PlayerHostResponse response = substitute(id(1), id(5));

            assertThat(response.id()).isEqualTo(id(5));
            assertThat(response.status()).isEqualTo(PlayerStatus.ACTIVE);
            assertThat(status(id(1))).isEqualTo(PlayerStatus.WITHDRAWN);
            assertThat(names(matchOf(categoryId, "1", "P1"))).containsExactlyInAnyOrder("P1 Test", "P4 Test");
            assertThat(names(matches(categoryId, "2").getFirst())).containsExactly("P5 Test");
            verify(notificationService).handleSubstitutionNotification(any(Player.class), any(Player.class), any(Match.class));

            submitWin(categoryId, "1", "P2");
            submitWin(categoryId, "2", "P5", userId(id(5)));
            nextStage();
            assertThat(stage(categoryId)).isEqualTo(Stage.FINISHED);
        }

        @Test
        void correctingTheReplacedWinnersResultIsNotFound() {
            setUpPlay();
            substitute(id(1), id(5));
            Match semiFinal = matchOf(categoryId, "1", "P1");
            var request = result(semiFinal, "P4", "6-6", "0-0");

            assertThatThrownBy(() -> participantAlterationService.correctResult(semiFinal.getId(), request, hostId(categoryId)))
                    .isInstanceOf(ResourceNotFoundException.class);
        }

        @Test
        void aPlayerWhoHasLostCannotBeReplaced() {
            setUpPlay();

            assertThatThrownBy(() -> substitute(id(4), id(5))).isInstanceOf(ConflictException.class);
        }

        @Test
        void onlyAReserveCanReplaceAnActivePlayer() {
            setUpPlay();
            assertThatThrownBy(() -> substitute(id(2), id(3))).isInstanceOf(ConflictException.class);

            substitute(id(1), id(5));
            assertThatThrownBy(() -> substitute(id(1), id(5))).isInstanceOf(ConflictException.class);
        }

        @Test
        void aReserveFromAnotherCategoryIsRefused() {
            setUpPlay();
            Category other = createCategory(CategoryType.OPEN_SINGLES, Stage.PLAY);
            Player otherReserve = addPlayer(other, "Other", true, 1);
            otherReserve.setStatus(PlayerStatus.RESERVE);
            flushAndClear();

            assertThatThrownBy(() -> substitute(id(1), otherReserve.getId())).isInstanceOf(GenericBadRequestException.class);
        }

        @Test
        void aReserveWhoDeletedTheirAccountIsRefused() {
            setUpPlay();
            find(Player.class, id(5)).getPlayerDetails().getUser().setDeletedAt(Instant.now());
            flushAndClear();

            assertThatThrownBy(() -> substitute(id(1), id(5))).isInstanceOf(ConflictException.class);
        }

        @Test
        void onlyTheHostCanSubstituteAndOnlyInPlay() {
            setUpPlay();
            var request = new PlayerSubstituteRequest(id(5));
            assertThatThrownBy(() -> playerReserveService.substitute(id(1), request, userId(id(1))))
                    .isInstanceOf(ForbiddenException.class);

            setStage(categoryId, Stage.FINISHED);
            assertThatThrownBy(() -> substitute(id(1), id(5))).isInstanceOf(IllegalStageException.class);
        }
    }

    // Teams are P1+P8, P2+P7, P3+P6 and P4+P5, with P9 and P10 in reserve. P1+P8 have won their semi-final.
    @Nested
    class DoublesSubstitution {
        private void setUpPlay() {
            setUpCategory(CategoryType.MEN_DOUBLES, Stage.REGISTRATION_CLOSED, 10);
            updateStatus(id(9), PlayerStatus.RESERVE);
            updateStatus(id(10), PlayerStatus.RESERVE);
            nextStage();
            saveTeams(categoryId, List.of(
                    List.of(id(1), id(8)), List.of(id(2), id(7)), List.of(id(3), id(6)), List.of(id(4), id(5))
            ));
            generateMatches(categoryId);
            nextStage();
            submitWin(categoryId, "1", "P1");
        }

        private List<Long> matchIdsSeenBy(Long playerId) {
            Long tournamentId = find(Category.class, categoryId).getTournament().getId();
            return matchService.getUserMatchesByTournament(tournamentId, userId(playerId)).stream().map(MatchResponse::id).toList();
        }

        @Test
        void aNewTeamPlaysTheNextMatchAndOldResultsKeepBothNames() {
            setUpPlay();
            Long semiFinalId = matchOf(categoryId, "1", "P1").getId();
            Long finalId = matches(categoryId, "2").getFirst().getId();
            Long oldTeamId = find(Player.class, id(1)).getTeam().getId();

            substitute(id(1), id(9));

            Team newTeam = find(Player.class, id(9)).getTeam();
            assertThat(newTeam.getId()).isNotEqualTo(oldTeamId);
            assertThat(newTeam.getStatus()).isEqualTo(TeamStatus.ACTIVE);
            assertThat(newTeam.getPlayers()).extracting(Player::getId).containsExactlyInAnyOrder(id(8), id(9));
            assertThat(find(Player.class, id(8)).getTeam().getId()).isEqualTo(newTeam.getId());

            Team oldTeam = find(Team.class, oldTeamId);
            assertThat(oldTeam.getStatus()).isEqualTo(TeamStatus.WITHDRAWN);
            assertThat(oldTeam.getPlayers()).extracting(Player::getId).containsExactlyInAnyOrder(id(1), id(8));

            assertThat(names(find(Match.class, semiFinalId))).anySatisfy(name -> assertThat(name).contains("P1 Test", "P8 Test"));
            assertThat(names(find(Match.class, finalId))).singleElement()
                    .satisfies(name -> assertThat(name).contains("P8 Test", "P9 Test"));

            // Each of the three sees the matches they were actually part of
            assertThat(matchIdsSeenBy(id(1))).containsExactly(semiFinalId);
            assertThat(matchIdsSeenBy(id(8))).containsExactlyInAnyOrder(semiFinalId, finalId);
            assertThat(matchIdsSeenBy(id(9))).containsExactly(finalId);
        }

        @Test
        void theNewTeamCanPlayOnToTheEnd() {
            setUpPlay();
            substitute(id(1), id(9));

            submitWin(categoryId, "1", "P2");
            submitWin(categoryId, "2", "P9", userId(id(9)));
            nextStage();

            assertThat(stage(categoryId)).isEqualTo(Stage.FINISHED);
        }

        @Test
        void bothPlayersOfATeamCanBeReplacedInTurn() {
            setUpPlay();
            substitute(id(1), id(9));
            substitute(id(8), id(10));

            assertThat(names(matches(categoryId, "2").getFirst())).singleElement()
                    .satisfies(name -> assertThat(name).contains("P9 Test", "P10 Test"));
            assertThat(names(matchOf(categoryId, "1", "P1"))).anySatisfy(name -> assertThat(name).contains("P1 Test", "P8 Test"));
            verify(notificationService, times(2)).handleSubstitutionNotification(any(), any(), any());
        }

        @Test
        void aLaterNameChangeShowsInOldResults() {
            setUpPlay();
            substitute(id(1), id(9));

            find(Player.class, id(1)).getPlayerDetails().getUser().setFirstName("Renamed");
            find(Player.class, id(8)).getPlayerDetails().getUser().setFirstName("Partner");
            flushAndClear();

            assertThat(names(matchOf(categoryId, "1", "Renamed"))).anySatisfy(name -> assertThat(name).contains("Renamed Test", "Partner Test"));
        }

        @Test
        void inMixedTheReserveMustBeTheSameGender() {
            setUpCategory(CategoryType.MIXED_DOUBLES, Stage.DRAW, 5);
            Category category = find(Category.class, categoryId);
            for (int i = 1; i <= 5; i++) ids.add(addPlayer(category, "W" + i, false, i).getId());
            find(Player.class, id(5)).setStatus(PlayerStatus.RESERVE);
            find(Player.class, id(10)).setStatus(PlayerStatus.RESERVE);
            flushAndClear();
            saveTeams(categoryId, List.of(
                    List.of(id(1), id(6)), List.of(id(2), id(7)), List.of(id(3), id(8)), List.of(id(4), id(9))
            ));
            generateMatches(categoryId);
            nextStage();

            assertThatThrownBy(() -> substitute(id(1), id(10))).isInstanceOf(GenericBadRequestException.class);
            substitute(id(1), id(5));
            assertThat(status(id(5))).isEqualTo(PlayerStatus.ACTIVE);
        }
    }
}
