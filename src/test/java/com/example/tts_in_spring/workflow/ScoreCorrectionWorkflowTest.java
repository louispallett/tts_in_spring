package com.example.tts_in_spring.workflow;

import com.example.tts_in_spring.category.Category;
import com.example.tts_in_spring.category.CategoryType;
import com.example.tts_in_spring.exception.ConflictException;
import com.example.tts_in_spring.exception.ForbiddenException;
import com.example.tts_in_spring.exception.GenericBadRequestException;
import com.example.tts_in_spring.exception.IllegalStageException;
import com.example.tts_in_spring.match.Match;
import com.example.tts_in_spring.match.dto.MatchResponse;
import com.example.tts_in_spring.participant.Participant;
import com.example.tts_in_spring.participant.ParticipantAlterationService;
import com.example.tts_in_spring.player.Player;
import com.example.tts_in_spring.tournament.Stage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;

// Semi-finals are P1 v P4 and P2 v P3. P1 submits a 6-6 win over P4, which the host then corrects.
class ScoreCorrectionWorkflowTest extends WorkflowTestBase {
    @Autowired
    private ParticipantAlterationService participantAlterationService;

    private Long categoryId;
    private Long hostId;
    private Long submitterId;
    private Long semiFinalId;

    @BeforeEach
    void setUp() {
        Category category = createCategory(CategoryType.MEN_SINGLES, Stage.DRAW);
        List<Player> players = addPlayers(category, 4);
        categoryId = category.getId();
        hostId = category.getTournament().getHost().getId();
        submitterId = players.getFirst().getPlayerDetails().getUser().getId();
        flushAndClear();

        generateMatches(categoryId);
        setStage(categoryId, Stage.PLAY);
        semiFinalId = matchOf(categoryId, "1", "P1").getId();
        submitWin(categoryId, "1", "P1", submitterId);
    }

    private Match semiFinal() {
        return find(Match.class, semiFinalId);
    }

    private Match finalMatch() {
        return matches(categoryId, "2").getFirst();
    }

    private MatchResponse correct(Long matchId, String winner, String winnerScore, String loserScore) {
        MatchResponse response = participantAlterationService.correctResult(
                matchId, result(find(Match.class, matchId), winner, winnerScore, loserScore), hostId
        );
        flushAndClear();
        return response;
    }

    private Participant participant(Match match, String name) {
        return match.getParticipants().stream()
                .filter(p -> participantMapper.getParticipantName(p).equals(name + " Test"))
                .findFirst().orElseThrow();
    }

    @Test
    void changingTheWinner_movesTheNewWinnerIntoTheNextMatch() {
        correct(semiFinalId, "P4", "6-7", "4-5");

        assertThat(participant(semiFinal(), "P4").isWinner()).isTrue();
        assertThat(participant(semiFinal(), "P4").getResultText()).isEqualTo("6-7");
        assertThat(participant(semiFinal(), "P1").isWinner()).isFalse();
        assertThat(participant(semiFinal(), "P1").getResultText()).isEqualTo("4-5");
        assertThat(names(finalMatch())).containsExactly("P4 Test");

        // The rest of the tournament carries on as normal
        submitWin(categoryId, "1", "P2");
        assertThat(names(finalMatch())).containsExactlyInAnyOrder("P4 Test", "P2 Test");
    }

    @Test
    void theOriginalSubmitterIsKeptAndTheCorrectionRecorded() {
        MatchResponse response = correct(semiFinalId, "P4", "6-6", "0-0");

        assertThat(response.score().submittedBy().id()).isEqualTo(submitterId);
        assertThat(response.score().correctedBy().id()).isEqualTo(hostId);

        assertThat(semiFinal().getScore().getSubmittedBy().getId()).isEqualTo(submitterId);
        assertThat(semiFinal().getScore().getCorrectedBy().getId()).isEqualTo(hostId);
        assertThat(semiFinal().getScore().getCorrectedAt()).isNotNull();

        verify(notificationService).handleScoreCorrectionNotification(any(Match.class), eq(hostId));
    }

    @Test
    void onceTheNextMatchIsPlayed_theScoreCanChangeButNotTheWinner() {
        submitWin(categoryId, "1", "P2");
        submitWin(categoryId, "2", "P1");

        assertThatThrownBy(() -> correct(semiFinalId, "P4", "6-6", "0-0")).isInstanceOf(ConflictException.class);
        em.clear();
        assertThat(participant(semiFinal(), "P1").isWinner()).isTrue();

        correct(semiFinalId, "P1", "7-6", "5-0");
        assertThat(participant(semiFinal(), "P1").getResultText()).isEqualTo("7-6");
        assertThat(names(finalMatch())).containsExactlyInAnyOrder("P1 Test", "P2 Test");
    }

    @Test
    void theFinalCanBeCorrected() {
        submitWin(categoryId, "1", "P2");
        submitWin(categoryId, "2", "P1");

        correct(finalMatch().getId(), "P2", "6-6", "1-1");

        assertThat(participant(finalMatch(), "P2").isWinner()).isTrue();
        assertThat(participant(finalMatch(), "P1").isWinner()).isFalse();
    }

    @Test
    void doubles_movesTheNewWinningTeamIntoTheNextMatch() {
        Category doubles = createCategory(CategoryType.MEN_DOUBLES, Stage.DRAW);
        List<Long> ids = addPlayers(doubles, 8).stream().map(Player::getId).toList();
        Long doublesId = doubles.getId();
        hostId = doubles.getTournament().getHost().getId();
        flushAndClear();

        saveTeams(doublesId, List.of(
                List.of(ids.get(0), ids.get(1)), List.of(ids.get(2), ids.get(3)),
                List.of(ids.get(4), ids.get(5)), List.of(ids.get(6), ids.get(7))
        ));
        generateMatches(doublesId);
        setStage(doublesId, Stage.PLAY);
        Long matchId = matchOf(doublesId, "1", "P1").getId();
        submitWin(doublesId, "1", "P1");

        correct(matchId, "P7", "6-6", "0-0");

        assertThat(matches(doublesId, "2").getFirst().getParticipants()).singleElement()
                .satisfies(p -> assertThat(p.getTeam().getPlayers()).extracting(Player::getId)
                        .containsExactlyInAnyOrder(ids.get(6), ids.get(7)));
    }

    @Test
    void isRefusedForAnyoneButTheHost() {
        var request = result(semiFinal(), "P4", "6-6", "0-0");

        assertThatThrownBy(() -> participantAlterationService.correctResult(semiFinalId, request, submitterId))
                .isInstanceOf(ForbiddenException.class);
    }

    @Test
    void isRefusedOutsidePlay() {
        setStage(categoryId, Stage.FINISHED);

        assertThatThrownBy(() -> correct(semiFinalId, "P4", "6-6", "0-0")).isInstanceOf(IllegalStageException.class);
    }

    @Test
    void isRefusedBeforeAScoreIsSubmitted() {
        Long unplayedId = matchOf(categoryId, "1", "P2").getId();

        assertThatThrownBy(() -> correct(unplayedId, "P2", "6-6", "0-0")).isInstanceOf(GenericBadRequestException.class);
    }

    @Test
    void isRefusedForParticipantsOfAnotherMatch() {
        var otherMatch = result(matchOf(categoryId, "1", "P2"), "P2", "6-6", "0-0");

        assertThatThrownBy(() -> participantAlterationService.correctResult(semiFinalId, otherMatch, hostId))
                .isInstanceOf(ConflictException.class);
    }
}
