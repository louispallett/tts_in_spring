package com.example.tts_in_spring.player;

import com.example.tts_in_spring.player_details.dto.PlayerDetailsResponse;
import com.example.tts_in_spring.category.*;
import com.example.tts_in_spring.category.dto.CategoryResponseLite;
import com.example.tts_in_spring.exception.ForbiddenException;
import com.example.tts_in_spring.player.dto.*;
import com.example.tts_in_spring.tournament.TournamentFinder;
import com.example.tts_in_spring.player_details.PlayerDetailsService;
import com.example.tts_in_spring.tournament_contact.TournamentContactService;
import com.example.tts_in_spring.user.UserFinder;
import com.example.tts_in_spring.user.dto.UserResponseLite;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.AssertionsForClassTypes.assertThatThrownBy;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class PlayerServiceTest {
    @Mock
    private PlayerRepository playerRepository;

    @Mock
    private PlayerMapper playerMapper;

    @Mock
    private PlayerFinder playerFinder;

    @Mock
    private CategoryFinder categoryFinder;

    @Mock
    private UserFinder userFinder;

    @Mock
    private TournamentFinder tournamentFinder;

    @Mock
    private TournamentContactService tournamentContactService;

    @Mock
    private PlayerDetailsService playerDetailsService;

    @InjectMocks
    private PlayerService playerService;

    private PlayerResponse buildPlayerResponse() {
        return new PlayerResponse(
                1000L,
                new PlayerDetailsResponse(500L, false, new UserResponseLite(2L, "John", "Doe")),
                null,
                new CategoryResponseLite(100L, CategoryType.MEN_SINGLES, "Mens Singles", Eligibility.MALE, false)
        );
    }

    private PlayerRequest buildPlayerRequest(Category category) {
        return new PlayerRequest(
            true,
	    CategoryType.MEN_SINGLES
        );
    }

    @Test
    void getAll_returnsMappedList() {
        Player player = PlayerTestBuilder.aPlayer().build();
        PlayerResponse response = buildPlayerResponse();

        when(playerRepository.findAll()).thenReturn(List.of(player));
        when(playerMapper.toResponse(player)).thenReturn(response);

        List<PlayerResponse> result = playerService.getAll();

        assertThat(result).containsExactly(response);
    }

    @Test
    void getAllPlayers_whenEmpty_returnsEmptyList() {
        when(playerRepository.findAll()).thenReturn(List.of());

        assertThat(playerService.getAll()).isEmpty();
    }

    @Test
    void getById_withPlayer_returnsMappedResponse() {
        Player player = PlayerTestBuilder.aPlayer().build();
        PlayerResponse response = buildPlayerResponse();

        when(playerFinder.getPlayerOrThrow(player.getId())).thenReturn(player);
        when(playerMapper.toResponse(player)).thenReturn(response);

        assertThat(playerService.getById(player.getId(), player.getPlayerDetails().getUser().getId())).isEqualTo(response);
    }

    @Test
    void getById_withHost_returnsMappedResponse() {
        Player player = PlayerTestBuilder.aPlayer().build();
        PlayerResponse response = buildPlayerResponse();

        when(playerFinder.getPlayerOrThrow(player.getId())).thenReturn(player);
        when(playerMapper.toResponse(player)).thenReturn(response);

        assertThat(playerService.getById(player.getId(), player.getCategory().getTournament().getHost().getId())).isEqualTo(response);
    }

    @Test
    void getById_whenNotAuthorised_throws403() {
        Player player = PlayerTestBuilder.aPlayer().build();

        when(playerFinder.getPlayerOrThrow(player.getId())).thenReturn(player);

        assertThatThrownBy(() -> playerService.getById(player.getId(), 3L))
                .isInstanceOf(ForbiddenException.class);
    }

    @Test
    void delete_whenHost_deletesPlayer() {
        Player player = PlayerTestBuilder.aPlayer().build();

        when(playerFinder.getPlayerOrThrow(player.getId())).thenReturn(player);

        playerService.delete(player.getId(), player.getCategory().getTournament().getHost().getId());

        verify(playerRepository).delete(player);
    }

    @Test
    void delete_whenPlayersOnlyCategoryInTournament_removesTheirContact() {
        Player player = PlayerTestBuilder.aPlayer().build();
        Long tournamentId = player.getCategory().getTournament().getId();
        Long playerUserId = player.getPlayerDetails().getUser().getId();

        when(playerFinder.getPlayerOrThrow(player.getId())).thenReturn(player);
        when(playerFinder.isPlayerInOtherCategory(playerUserId, tournamentId, player.getCategory().getId())).thenReturn(false);

        playerService.delete(player.getId(), player.getCategory().getTournament().getHost().getId());

        verify(playerRepository).delete(player);
        verify(playerDetailsService).deleteAllByTournamentAndUsers(tournamentId, List.of(playerUserId));
    }

    @Test
    void delete_whenPlayerIsInAnotherCategory_keepsTheirContact() {
        Player player = PlayerTestBuilder.aPlayer().build();
        Long tournamentId = player.getCategory().getTournament().getId();
        Long playerUserId = player.getPlayerDetails().getUser().getId();

        when(playerFinder.getPlayerOrThrow(player.getId())).thenReturn(player);
        when(playerFinder.isPlayerInOtherCategory(playerUserId, tournamentId, player.getCategory().getId())).thenReturn(true);

        playerService.delete(player.getId(), player.getCategory().getTournament().getHost().getId());

        verify(playerRepository).delete(player);
        verify(playerDetailsService, never()).deleteAllByTournamentAndUsers(any(), any());
    }
}
