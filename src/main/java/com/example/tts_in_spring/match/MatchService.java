package com.example.tts_in_spring.match;

import com.example.tts_in_spring.category.Category;
import com.example.tts_in_spring.category.CategoryFinder;
import com.example.tts_in_spring.exception.ForbiddenException;
import com.example.tts_in_spring.exception.GenericBadRequestException;
import com.example.tts_in_spring.exception.ResourceNotFoundException;
import com.example.tts_in_spring.match.dto.*;
import com.example.tts_in_spring.observer.ObserverFinder;
import com.example.tts_in_spring.participant.Participant;
import com.example.tts_in_spring.player.Player;
import com.example.tts_in_spring.player.PlayerFinder;
import com.example.tts_in_spring.team.Team;
import com.example.tts_in_spring.team.TeamFinder;
import com.example.tts_in_spring.tournament.Stage;
import com.example.tts_in_spring.tournament.Tournament;
import com.example.tts_in_spring.tournament.TournamentFinder;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class MatchService {
    private final MatchRepository matchRepository;
    private final MatchMapper matchMapper;
    private final MatchFinder matchFinder;
    private final CategoryFinder categoryFinder;
    private final PlayerFinder playerFinder;
    private final TeamFinder teamFinder;
    private final TournamentFinder tournamentFinder;
    private final ObserverFinder observerFinder;

    @Transactional(readOnly = true)
    public List<MatchResponse> getAll() {
        return matchRepository.findAll()
                .stream()
                .map(matchMapper::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public MatchResponse getById(Long id, Long userId) {
        Match match = matchFinder.getMatchOrThrow(id);
        matchFinder.assertHost(match, userId);

        return matchMapper.toResponse(match);
    }

    @Transactional(readOnly = true)
    public List<MatchResponse> getByCategory(Long categoryId, Long userId) {
        Category category = categoryFinder.getCategoryOrThrow(categoryId);
        categoryFinder.assertHost(category, userId);

        return category.getMatches().stream().map(matchMapper::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<MatchResponse> getByTournament(Long tournamentId, Long userId) {
        Tournament tournament = tournamentFinder.getTournamentOrThrow(tournamentId);

        if (!tournament.getHost().getId().equals(userId)) {
            if (!playerFinder.isPlayerInTournament(userId, tournamentId) && !observerFinder.isObserver(userId, tournamentId))
                throw new ForbiddenException("You are not a host, player, or observer of this tournament");

            tournamentFinder.assertStageIn(tournament.getStage(), Stage.PLAY, Stage.FINISHED);
        }

        return matchRepository.findByCategory_Tournament_IdOrderById(tournamentId)
                .stream()
                .map(matchMapper::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<MatchResponse> getUserMatchesByTournament(Long tournamentId, Long userId) {
        Tournament tournament = tournamentFinder.getTournamentOrThrow(tournamentId);
        tournamentFinder.assertStageIn(tournament.getStage(), Stage.PLAY, Stage.FINISHED);

        List<Player> players = playerFinder.getUserPlayersInTournament(userId, tournamentId);
        List<Match> matches = new ArrayList<>();

        for (Player player : players) {
            if (player.getCategory().isDoubles()) {
                for (Team team : teamFinder.getTeamsByPlayer(player.getId())) {
                    for (Participant participant : team.getParticipants()) {
                        matches.add(participant.getMatch());
                    }
                }
            } else {
                for (Participant participant : player.getParticipants()) {
                    matches.add(participant.getMatch());
                }
            }
        }

        return matches.stream().map(matchMapper::toResponse).toList();
    }

    @Transactional
    public List<MatchResponseLite> submitDeadlinesByRound(
            Long categoryId,
            MatchUpdateDeadlinesByRoundRequest request,
            Long userId
    ) {
        Category category = categoryFinder.getCategoryOrThrow(categoryId);
        categoryFinder.assertHost(category, userId);

        if (category.getMatches().isEmpty())
            throw new ResourceNotFoundException("No matches in this category");

        Map<String, DeadlineByRoundRequest> requestByRound = request.rounds()
                .stream()
                .collect(Collectors.toMap(
                        DeadlineByRoundRequest::tournamentRoundText,
                        Function.identity()
                ));

        List<MatchResponseLite> updatedMatches = new ArrayList<>();

        for (Match match : category.getMatches()) {
            DeadlineByRoundRequest roundRequest = requestByRound.get(match.getTournamentRoundText());

            if (roundRequest == null)
                throw new GenericBadRequestException("No deadline supplied for round " + match.getTournamentRoundText());

            updatedMatches.add(updateDeadline(
                    match.getId(),
                    new MatchUpdateDeadlineRequest(roundRequest.deadline()),
                    userId
            ));
        }

        return updatedMatches;
    }

    @Transactional
    public MatchResponseLite updateDeadline(
            Long id,
            MatchUpdateDeadlineRequest request,
            Long userId
    ) {
        Match match = matchFinder.getMatchOrThrow(id);
        matchFinder.assertHost(match, userId);

        matchMapper.updateDeadlineEntity(request, match);
        return matchMapper.toResponseLite(match);
    }

    @Transactional
    public void delete(Long id, Long userId) {
        Match match = matchFinder.getMatchOrThrow(id);
        matchFinder.assertHost(match, userId);

        matchRepository.delete(match);
    }
}
