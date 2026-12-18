package com.example.tts_in_spring.tournament_contact;

import com.example.tts_in_spring.exception.ForbiddenException;
import com.example.tts_in_spring.match.Match;
import com.example.tts_in_spring.match.MatchFinder;
import com.example.tts_in_spring.match.State;
import com.example.tts_in_spring.participant.Participant;
import com.example.tts_in_spring.player.Player;
import com.example.tts_in_spring.tournament.Stage;
import com.example.tts_in_spring.tournament.Tournament;
import com.example.tts_in_spring.tournament_contact.dto.TournamentContactRequest;
import com.example.tts_in_spring.tournament_contact.dto.TournamentContactResponse;
import com.example.tts_in_spring.tournament_contact.dto.TournamentContactResponseLite;
import com.example.tts_in_spring.tournament_contact.dto.TournamentContactUpdateRequest;
import com.example.tts_in_spring.user.UserMapper;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Service
@Validated
@RequiredArgsConstructor
public class TournamentContactService {
    private final TournamentContactRepository tournamentContactRepository;
    private final TournamentContactMapper tournamentContactMapper;
    private final TournamentContactFinder tournamentContactFinder;
    private final MatchFinder matchFinder;
    private final UserMapper userMapper;

    @Transactional(readOnly = true)
    public List<TournamentContactResponse> getByMatch(Long matchId, Long userId) {
        Match match = matchFinder.getMatchOrThrow(matchId);

        if (!matchFinder.isParticipant(match, userId)) {
            throw new ForbiddenException("Not a participant in match " + match.getId());
        }

        Tournament tournament = match.getCategory().getTournament();

        if (!tournament.getStage().equals(Stage.PLAY) || !match.getState().equals(State.SCHEDULED)) {
            return List.of();
        }

        return match.getParticipants().stream()
                .map(TournamentContactService::playersOf)
                .flatMap(List::stream)
                .map(opponent -> tournamentContactFinder.findByPlayer(opponent, tournament.getId()))
                .flatMap(Optional::stream)
                .map(this::toResponse)
                .toList();
    }

    // A participant is either a single player (singles) or a team (doubles). Reading whichever is set, rather than
    // branching on category.isDoubles(), means a malformed participant yields no players instead of an NPE.
    private static List<Player> playersOf(Participant participant) {
        if (participant.getTeam() != null) {
            return participant.getTeam().getPlayers();
        }

        return participant.getPlayer() == null ? List.of() : List.of(participant.getPlayer());
    }

    private TournamentContactResponse toResponse(TournamentContact contact) {
        return new TournamentContactResponse(
                contact.getId(),
                contact.getMobCode(),
                contact.getMobile(),
                userMapper.toResponseLite(contact.getUser())
        );
    }

    @Transactional
    public TournamentContact create(@Valid TournamentContactRequest request) {
        return tournamentContactRepository
                .findByUserIdAndTournamentId(request.user().getId(), request.tournament().getId())
                .orElseGet(() -> tournamentContactRepository.save(
                        tournamentContactMapper.toEntity(request)
                ));
    }

    @Transactional
    public TournamentContactResponseLite update(Long id, TournamentContactUpdateRequest request, Long userId) {
        TournamentContact tournamentContact = tournamentContactFinder.getByIdOrThrow(id);
        tournamentContactFinder.assertOwner(tournamentContact, userId);

        tournamentContactMapper.updateEntity(new TournamentContactUpdateRequest(
                request.mobCode().trim(),
                request.mobile().trim()
        ), tournamentContact);

        return tournamentContactMapper.toResponseLite(tournamentContact);
    }

    @Transactional
    public void deleteAllByTournament(Long tournamentId) {
        tournamentContactRepository.deleteAllByTournamentId(tournamentId);
    }

    @Transactional
    public void deleteAllByTournamentAndUsers(Long tournamentId, Collection<Long> userIds) {
        if (userIds.isEmpty()) return;

        tournamentContactRepository.deleteAllByTournamentIdAndUserIdIn(tournamentId, userIds);
    }

    @Transactional
    public void deleteAllByUser(Long userId) {
        tournamentContactRepository.deleteAllByUserId(userId);
    }

    @Transactional
    public void delete(Long id) {
        TournamentContact tournamentContact = tournamentContactFinder.getByIdOrThrow(id);

        tournamentContactRepository.delete(tournamentContact);
    }
}
