package com.example.tts_in_spring.player;

import com.example.tts_in_spring.category.Category;
import com.example.tts_in_spring.exception.ConflictException;
import com.example.tts_in_spring.exception.GenericBadRequestException;
import com.example.tts_in_spring.match.State;
import com.example.tts_in_spring.notification.NotificationService;
import com.example.tts_in_spring.participant.Participant;
import com.example.tts_in_spring.player.dto.PlayerHostResponse;
import com.example.tts_in_spring.player.dto.PlayerSubstituteRequest;
import com.example.tts_in_spring.player.dto.PlayerUpdateStatusRequest;
import com.example.tts_in_spring.team.Team;
import com.example.tts_in_spring.team.TeamRepository;
import com.example.tts_in_spring.team.TeamStatus;
import com.example.tts_in_spring.tournament.Stage;
import com.example.tts_in_spring.tournament.TournamentFinder;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/* Reserves are players left out when a category has too many (e.g. an odd number in doubles). The host puts them in
 * reserve in REGISTRATION_CLOSED and can bring them in during PLAY, if another player drops out.
 */
@Service
@RequiredArgsConstructor
public class PlayerReserveService {
    private final PlayerFinder playerFinder;
    private final PlayerMapper playerMapper;
    private final TeamRepository teamRepository;
    private final TournamentFinder tournamentFinder;
    private final NotificationService notificationService;

    @Transactional
    public PlayerHostResponse updateStatus(Long id, PlayerUpdateStatusRequest request, Long userId) {
        Player player = playerFinder.getPlayerOrThrow(id);
        playerFinder.assertHost(player, userId);
        tournamentFinder.assertStage(player.getCategory().getTournament().getStage(), Stage.REGISTRATION_CLOSED);

        if (request.status() == PlayerStatus.WITHDRAWN)
            throw new GenericBadRequestException("A player is only withdrawn by bringing in a reserve to replace them");

        if (player.getStatus() != request.status()) {
            player.setStatus(request.status());
            notificationService.handlePlayerStatusNotification(player);
        }

        return playerMapper.toHostResponse(player);
    }

    // Replaces a player with a reserve in their unplayed match. Matches they have already played are left as they are.
    @Transactional
    public PlayerHostResponse substitute(Long id, PlayerSubstituteRequest request, Long userId) {
        Player outgoing = playerFinder.getPlayerOrThrow(id);
        playerFinder.assertHost(outgoing, userId);
        tournamentFinder.assertStage(outgoing.getCategory().getTournament().getStage(), Stage.PLAY);

        Player reserve = playerFinder.getPlayerOrThrow(request.reservePlayerId());
        assertCanReplace(outgoing, reserve);

        Participant participant = getUnplayedParticipantOrThrow(outgoing);

        if (outgoing.getCategory().isDoubles()) {
            participant.setTeam(replaceInTeam(outgoing, reserve));
        } else {
            participant.setPlayer(reserve);
        }

        outgoing.setStatus(PlayerStatus.WITHDRAWN);
        reserve.setStatus(PlayerStatus.ACTIVE);

        notificationService.handleSubstitutionNotification(outgoing, reserve, participant.getMatch());

        return playerMapper.toHostResponse(reserve);
    }

    private void assertCanReplace(Player outgoing, Player reserve) {
        Category category = outgoing.getCategory();

        if (!reserve.getCategory().getId().equals(category.getId()))
            throw new GenericBadRequestException("Both players must be in the same category");

        if (outgoing.getStatus() != PlayerStatus.ACTIVE)
            throw new ConflictException("The player being replaced is not active in this category");

        if (reserve.getStatus() != PlayerStatus.RESERVE)
            throw new ConflictException("The replacement is not a reserve in this category");

        if (reserve.getPlayerDetails().getUser().getDeletedAt() != null)
            throw new ConflictException("The replacement has deleted their account");

        if (category.getCategoryType().requiresGenderBalance()
                && outgoing.getPlayerDetails().isMale() != reserve.getPlayerDetails().isMale())
            throw new GenericBadRequestException(
                    "Players must be the same gender to be replaced in " + category.getCategoryType().getDisplayName()
            );
    }

    // Single elimination, so a player still in the tournament has exactly one unplayed match
    private Participant getUnplayedParticipantOrThrow(Player player) {
        List<Participant> participants = player.getTeam() == null
                ? player.getParticipants()
                : player.getTeam().getParticipants();

        return participants.stream()
                .filter(p -> p.getMatch().getState() == State.SCHEDULED)
                .findFirst()
                .orElseThrow(() -> new ConflictException("The player being replaced has no match left to play in this category"));
    }

    // A new team, rather than changing the old one, so the old team's results still show who played in them
    private Team replaceInTeam(Player outgoing, Player reserve) {
        Team oldTeam = outgoing.getTeam();
        Player partner = oldTeam.getPlayers().stream()
                .filter(p -> !p.getId().equals(outgoing.getId()))
                .findFirst()
                .orElseThrow(() -> new ConflictException("Team " + oldTeam.getId() + " does not have two players"));

        Team newTeam = new Team();
        newTeam.setCategory(oldTeam.getCategory());
        newTeam.getPlayers().addAll(List.of(partner, reserve));
        teamRepository.save(newTeam);

        partner.setTeam(newTeam);
        reserve.setTeam(newTeam);
        oldTeam.setStatus(TeamStatus.WITHDRAWN);

        return newTeam;
    }
}
