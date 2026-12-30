package com.example.tts_in_spring.workflow;

import com.example.tts_in_spring.category.Category;
import com.example.tts_in_spring.category.CategoryType;
import com.example.tts_in_spring.match.Match;
import com.example.tts_in_spring.match.State;
import com.example.tts_in_spring.participant.Participant;
import com.example.tts_in_spring.tournament.Stage;
import com.example.tts_in_spring.tournament.TournamentStageService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import static org.assertj.core.api.Assertions.assertThat;

class FullTournamentWorkflowTest extends WorkflowTestBase {
    @Autowired
    private TournamentStageService tournamentStageService;

    private void nextStage(Long categoryId) {
        tournamentStageService.nextStage(find(Category.class, categoryId).getTournament().getId(), hostId(categoryId));
        flushAndClear();
    }

    @Test
    void singles_playsFromRegistrationClosedToFinished() {
        Category category = createCategory(CategoryType.MEN_SINGLES, Stage.REGISTRATION_CLOSED);
        Long categoryId = category.getId();
        addPlayers(category, 4);
        flushAndClear();

        nextStage(categoryId);
        generateMatches(categoryId);
        nextStage(categoryId);
        assertThat(stage(categoryId)).isEqualTo(Stage.PLAY);

        submitWin(categoryId, "1", "P1");
        submitWin(categoryId, "1", "P2");
        assertThat(names(matches(categoryId, "2").getFirst())).containsExactlyInAnyOrder("P1 Test", "P2 Test");

        submitWin(categoryId, "2", "P2");

        Match finalMatch = matches(categoryId, "2").getFirst();
        assertThat(finalMatch.getState()).isEqualTo(State.SCORE_DONE);
        assertThat(finalMatch.getParticipants()).filteredOn(Participant::isWinner).singleElement()
                .satisfies(winner -> assertThat(participantMapper.getParticipantName(winner)).isEqualTo("P2 Test"));

        nextStage(categoryId);
        assertThat(stage(categoryId)).isEqualTo(Stage.FINISHED);
    }
}
