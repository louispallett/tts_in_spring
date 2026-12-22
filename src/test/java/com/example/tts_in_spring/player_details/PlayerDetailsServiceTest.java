package com.example.tts_in_spring.player_details;

import com.example.tts_in_spring.exception.ConflictException;
import com.example.tts_in_spring.exception.ForbiddenException;
import com.example.tts_in_spring.player_details.dto.*;
import com.example.tts_in_spring.tournament.Stage;
import com.example.tts_in_spring.tournament.TournamentFinder;
import com.example.tts_in_spring.tournament_contact.TournamentContactService;
import com.example.tts_in_spring.user.dto.UserResponseLite;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class PlayerDetailsServiceTest {
    @Mock
    private PlayerDetailsRepository playerDetailsRepository;

    @Mock
    private PlayerDetailsMapper playerDetailsMapper;

    @Mock
    private PlayerDetailsFinder playerDetailsFinder;

    @Mock
    private TournamentFinder tournamentFinder;

    @Mock
    private TournamentContactService tournamentContactService;

    @InjectMocks
    private PlayerDetailsService playerDetailsService;

    private static PlayerDetailsHostResponse hostResponse(PlayerDetails playerDetails) {
        return new PlayerDetailsHostResponse(
                playerDetails.getId(),
                playerDetails.isMale(),
                playerDetails.isSeeded(),
                playerDetails.getRank(),
                new UserResponseLite(playerDetails.getUser().getId(), "John", "Doe")
        );
    }

    @Test
    void getAll_returnsMappedResponses() {
        PlayerDetails playerDetails = PlayerDetailsTestBuilder.aPlayerDetails().build();
        PlayerDetailsResponse response = new PlayerDetailsResponse(500L, true, new UserResponseLite(2L, "John", "Doe"));

        when(playerDetailsRepository.findAll()).thenReturn(List.of(playerDetails));
        when(playerDetailsMapper.toResponse(playerDetails)).thenReturn(response);

        assertThat(playerDetailsService.getAll()).containsExactly(response);
    }

    @Test
    void create_whenUserHasNoDetailsInTournament_savesNewDetails() {
        PlayerDetails mapped = PlayerDetailsTestBuilder.aPlayerDetails().withId(null).build();
        PlayerDetailsRequest request = new PlayerDetailsRequest(mapped.getTournament(), mapped.getUser(), true);
        PlayerDetails saved = PlayerDetailsTestBuilder.aPlayerDetails().build();

        when(playerDetailsRepository.findByUserIdAndTournamentId(
                request.user().getId(), request.tournament().getId())).thenReturn(Optional.empty());
        when(playerDetailsMapper.toEntity(request)).thenReturn(mapped);
        when(playerDetailsRepository.save(mapped)).thenReturn(saved);

        assertThat(playerDetailsService.create(request)).isSameAs(saved);
    }

    // A user joining a second category in the same tournament reuses their details, keeping any rank or seeding
    // the host has already given them.
    @Test
    void create_whenUserAlreadyHasDetailsWithSameGender_returnsExistingWithoutSaving() {
        PlayerDetails existing = PlayerDetailsTestBuilder.aPlayerDetails().withMale(true).withSeeded(true).withRank(2).build();
        PlayerDetailsRequest request = new PlayerDetailsRequest(existing.getTournament(), existing.getUser(), true);

        when(playerDetailsRepository.findByUserIdAndTournamentId(
                request.user().getId(), request.tournament().getId())).thenReturn(Optional.of(existing));

        PlayerDetails result = playerDetailsService.create(request);

        assertThat(result).isSameAs(existing);
        assertThat(result.isSeeded()).isTrue();
        assertThat(result.getRank()).isEqualTo(2);
        verify(playerDetailsRepository, never()).save(any());
        verifyNoInteractions(playerDetailsMapper);
    }

    @Test
    void create_whenUserAlreadyHasDetailsWithDifferentGender_throwsConflictAndSavesNothing() {
        PlayerDetails existing = PlayerDetailsTestBuilder.aPlayerDetails().withMale(true).build();
        PlayerDetailsRequest request = new PlayerDetailsRequest(existing.getTournament(), existing.getUser(), false);

        when(playerDetailsRepository.findByUserIdAndTournamentId(
                request.user().getId(), request.tournament().getId())).thenReturn(Optional.of(existing));

        assertThatThrownBy(() -> playerDetailsService.create(request))
                .isInstanceOf(ConflictException.class)
                .hasMessage("Gender must match your other categories in this tournament");

        assertThat(existing.isMale()).isTrue();
        verify(playerDetailsRepository, never()).save(any());
        verifyNoInteractions(playerDetailsMapper);
    }

    @Test
    void updateRank_whenHost_updatesRankAndReturnsHostResponse() {
        PlayerDetails playerDetails = PlayerDetailsTestBuilder.aPlayerDetails().build();
        PlayerDetailsUpdateRankRequest request = new PlayerDetailsUpdateRankRequest(3);
        PlayerDetailsHostResponse response = hostResponse(playerDetails);
        Long hostId = playerDetails.getTournament().getHost().getId();

        when(playerDetailsFinder.getByIdOrThrow(playerDetails.getId())).thenReturn(playerDetails);
        when(playerDetailsMapper.toHostResponse(playerDetails)).thenReturn(response);

        assertThat(playerDetailsService.updateRank(playerDetails.getId(), request, hostId)).isSameAs(response);

        verify(tournamentFinder).assertHost(playerDetails.getTournament(), hostId);
        verify(playerDetailsMapper).updateRankEntity(request, playerDetails);
    }

    @Test
    void updateRank_whenNotHost_throwsAndUpdatesNothing() {
        PlayerDetails playerDetails = PlayerDetailsTestBuilder.aPlayerDetails().build();

        when(playerDetailsFinder.getByIdOrThrow(playerDetails.getId())).thenReturn(playerDetails);
        doThrow(new ForbiddenException()).when(tournamentFinder).assertHost(playerDetails.getTournament(), 3L);

        assertThatThrownBy(() -> playerDetailsService.updateRank(
                playerDetails.getId(), new PlayerDetailsUpdateRankRequest(3), 3L
        )).isInstanceOf(ForbiddenException.class);

        verifyNoInteractions(playerDetailsMapper);
    }

    @Test
    void updateSeeded_whenHost_updatesSeededAndReturnsHostResponse() {
        PlayerDetails playerDetails = PlayerDetailsTestBuilder.aPlayerDetails().build();
        PlayerDetailsUpdateSeededRequest request = new PlayerDetailsUpdateSeededRequest(true);
        PlayerDetailsHostResponse response = hostResponse(playerDetails);
        Long hostId = playerDetails.getTournament().getHost().getId();

        when(playerDetailsFinder.getByIdOrThrow(playerDetails.getId())).thenReturn(playerDetails);
        when(playerDetailsMapper.toHostResponse(playerDetails)).thenReturn(response);

        assertThat(playerDetailsService.updateSeeded(playerDetails.getId(), request, hostId)).isSameAs(response);

        verify(tournamentFinder).assertHost(playerDetails.getTournament(), hostId);
        verify(playerDetailsMapper).updateSeededEntity(request, playerDetails);
    }

    @Test
    void updateSeeded_whenNotHost_throwsAndUpdatesNothing() {
        PlayerDetails playerDetails = PlayerDetailsTestBuilder.aPlayerDetails().build();

        when(playerDetailsFinder.getByIdOrThrow(playerDetails.getId())).thenReturn(playerDetails);
        doThrow(new ForbiddenException()).when(tournamentFinder).assertHost(playerDetails.getTournament(), 3L);

        assertThatThrownBy(() -> playerDetailsService.updateSeeded(
                playerDetails.getId(), new PlayerDetailsUpdateSeededRequest(true), 3L
        )).isInstanceOf(ForbiddenException.class);

        verifyNoInteractions(playerDetailsMapper);
    }

    // Contacts reference PlayerDetails, so they must go first or the PlayerDetails delete hits a foreign key.
    @Test
    void deleteAllByTournamentAndUsers_deletesContactsBeforePlayerDetails() {
        List<Long> userIds = List.of(2L, 3L);

        playerDetailsService.deleteAllByTournamentAndUsers(10L, userIds);

        InOrder inOrder = inOrder(tournamentContactService, playerDetailsRepository);
        inOrder.verify(tournamentContactService).deleteAllByTournamentAndUsers(10L, userIds);
        inOrder.verify(playerDetailsRepository).deleteAllByTournamentIdAndUserIdIn(10L, userIds);
    }

    @Test
    void deleteAllByTournamentAndUsers_withNoUsers_deletesNothing() {
        playerDetailsService.deleteAllByTournamentAndUsers(10L, List.of());

        verifyNoInteractions(tournamentContactService, playerDetailsRepository);
    }

    @Test
    void deleteAllByUserAndStages_deletesUsersDetailsAtThoseStages() {
        List<Stage> stages = List.of(Stage.REGISTRATION, Stage.REGISTRATION_CLOSED);

        playerDetailsService.deleteAllByUserAndStages(2L, stages);

        verify(playerDetailsRepository).deleteAllByUserIdAndTournamentStageIn(2L, stages);
        verifyNoInteractions(tournamentContactService);
    }
}
