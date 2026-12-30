package com.example.tts_in_spring.participant;

import com.example.tts_in_spring.exception.ConflictException;
import com.example.tts_in_spring.exception.GenericBadRequestException;
import com.example.tts_in_spring.exception.ResourceNotFoundException;
import com.example.tts_in_spring.match.Match;
import com.example.tts_in_spring.match.MatchFinder;
import com.example.tts_in_spring.match.MatchMapper;
import com.example.tts_in_spring.match.State;
import com.example.tts_in_spring.match.dto.MatchResponse;
import com.example.tts_in_spring.match.dto.SubmitScoreRequest;
import com.example.tts_in_spring.notification.NotificationService;
import com.example.tts_in_spring.participant.dto.ParticipantSubmitScoreRequest;
import com.example.tts_in_spring.participant.dto.ParticipantUpdateWinnerRequest;
import com.example.tts_in_spring.participant.dto.UpdateResultTextRequest;
import com.example.tts_in_spring.score.ScoreService;
import com.example.tts_in_spring.tournament.Stage;
import com.example.tts_in_spring.tournament.TournamentFinder;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ParticipantAlterationService {
    private final MatchFinder matchFinder;
    private final MatchMapper matchMapper;
    private final ParticipantFinder participantFinder;
    private final ParticipantService participantService;
    private final TournamentFinder tournamentFinder;
    private final ScoreService scoreService;
    private final NotificationService notificationService;

    // Lets the host replace a submitted result with the correct one. If the winner changes, the new winner also takes the
    // old winner's place in the next match, which is only possible until that match has been played.
    @Transactional
    public MatchResponse correctResult(Long matchId, SubmitScoreRequest request, Long userId) {
        Match match = matchFinder.getMatchOrThrow(matchId);
        matchFinder.assertHost(match, userId);
        tournamentFinder.assertStage(match.getCategory().getTournament().getStage(), Stage.PLAY);

        if (match.getState() != State.SCORE_DONE)
            throw new GenericBadRequestException("Match score not submitted. Please submit score through standard procedure.");

        participantFinder.assertValidResult(request.participants());

        List<Participant> participants = request.participants().stream()
                .map(p -> participantFinder.getParticipantOrThrow(p.id()))
                .toList();
        participantFinder.assertParticipants(participants, match);

        // A valid result has exactly two participants, one of them the winner
        int winnerIndex = request.participants().getFirst().winner() ? 0 : 1;
        Participant winner = participants.get(winnerIndex);
        Participant loser = participants.get(1 - winnerIndex);

        if (!winner.isWinner()) replaceInNextMatch(loser, winner, match);

        for (ParticipantSubmitScoreRequest participant : request.participants()) {
            participantService.updateResultText(participant.id(), new UpdateResultTextRequest(participant.resultText()), userId);
            participantService.updateWinner(participant.id(), new ParticipantUpdateWinnerRequest(participant.winner()), userId);
        }

        scoreService.recordCorrection(match, userId);
        notificationService.handleScoreCorrectionNotification(match, userId);

        return matchMapper.toResponse(match);
    }

    private void replaceInNextMatch(Participant oldWinner, Participant newWinner, Match match) {
        Match nextMatch = match.getNextMatch();
        if (nextMatch == null) return; // The final

        if (nextMatch.getState() != State.SCHEDULED)
            throw new ConflictException("The next match has already been played, so the winner of this match can no longer be changed");

        // Not found if a reserve has since replaced the old winner
        Participant oldWinnerInNextMatch = nextMatch.getParticipants().stream()
                .filter(p -> isSamePlayerOrTeam(p, oldWinner))
                .findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("The previous winner was not found in the next match"));

        oldWinnerInNextMatch.setPlayer(newWinner.getPlayer());
        oldWinnerInNextMatch.setTeam(newWinner.getTeam());
    }

    // A participant has either a team (doubles) or a player (singles)
    private static boolean isSamePlayerOrTeam(Participant a, Participant b) {
        if (a.getTeam() != null && b.getTeam() != null) return a.getTeam().getId().equals(b.getTeam().getId());
        if (a.getPlayer() != null && b.getPlayer() != null) return a.getPlayer().getId().equals(b.getPlayer().getId());
        return false;
    }
}
