package com.example.tts_in_spring.player_details;

import com.example.tts_in_spring.exception.ConflictException;
import com.example.tts_in_spring.player_details.dto.*;
import com.example.tts_in_spring.tournament.Stage;
import com.example.tts_in_spring.tournament.TournamentFinder;
import com.example.tts_in_spring.tournament_contact.TournamentContactService;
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
public class PlayerDetailsService {
    private final PlayerDetailsRepository playerDetailsRepository;
    private final PlayerDetailsMapper playerDetailsMapper;
    private final PlayerDetailsFinder playerDetailsFinder;
    private final TournamentFinder tournamentFinder;
    private final TournamentContactService tournamentContactService;

    @Transactional(readOnly = true)
    public List<PlayerDetailsResponse> getAll() {
        return playerDetailsRepository.findAll()
                .stream()
                .map(playerDetailsMapper::toResponse)
                .toList();
    }

    @Transactional
    public PlayerDetails create(@Valid PlayerDetailsRequest request) {
        Optional<PlayerDetails> existing = playerDetailsRepository
                .findByUserIdAndTournamentId(request.user().getId(), request.tournament().getId());

        if (existing.isPresent()) {
            if (existing.get().isMale() != request.male())
                throw new ConflictException("Gender must match your other categories in this tournament");

            return existing.get();
        }

        return playerDetailsRepository.save(
                playerDetailsMapper.toEntity(new PlayerDetailsRequest(
                        request.tournament(),
                        request.user(),
                        request.male()
                ))
        );
    }

    @Transactional
    public PlayerDetailsHostResponse updateRank(
            Long id,
            PlayerDetailsUpdateRankRequest request,
            Long userId
    ) {
        PlayerDetails playerDetails = playerDetailsFinder.getByIdOrThrow(id);
        tournamentFinder.assertHost(playerDetails.getTournament(), userId);

        playerDetailsMapper.updateRankEntity(request, playerDetails);

        return playerDetailsMapper.toHostResponse(playerDetails);
    }

    @Transactional
    public PlayerDetailsHostResponse updateSeeded(
            Long id,
            PlayerDetailsUpdateSeededRequest request,
            Long userId
    ) {
        PlayerDetails playerDetails = playerDetailsFinder.getByIdOrThrow(id);
        tournamentFinder.assertHost(playerDetails.getTournament(), userId);

        playerDetailsMapper.updateSeededEntity(request, playerDetails);

        return playerDetailsMapper.toHostResponse(playerDetails);
    }

    // For users leaving a tournament (their last player in it was removed): deletes their contacts, then their
    // PlayerDetails, which the contacts reference. Their players must already be deleted. Both are bulk deletes that
    // clear the persistence context, so call this last.
    @Transactional
    public void deleteAllByTournamentAndUsers(Long tournamentId, Collection<Long> userIds) {
        if (userIds.isEmpty()) return;

        tournamentContactService.deleteAllByTournamentAndUsers(tournamentId, userIds);
        playerDetailsRepository.deleteAllByTournamentIdAndUserIdIn(tournamentId, userIds);
    }

    // For account deletion: the user's PlayerDetails in tournaments at the given stages. Their players and contacts
    // in those tournaments must already be deleted. A bulk delete that clears the persistence context.
    @Transactional
    public void deleteAllByUserAndStages(Long userId, Collection<Stage> stages) {
        playerDetailsRepository.deleteAllByUserIdAndTournamentStageIn(userId, stages);
    }
}
