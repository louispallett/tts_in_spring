package com.example.tts_in_spring.team;

import com.example.tts_in_spring.player_details.dto.PlayerDetailsHostResponse;
import com.example.tts_in_spring.category.*;
import com.example.tts_in_spring.category.dto.CategoryResponseLite;
import com.example.tts_in_spring.exception.ForbiddenException;
import com.example.tts_in_spring.player.Player;
import com.example.tts_in_spring.exception.TeamGenerationException;
import com.example.tts_in_spring.player.PlayerMapper;
import com.example.tts_in_spring.player.PlayerService;
import com.example.tts_in_spring.player.dto.AddTeamRequest;
import com.example.tts_in_spring.player.PlayerTestBuilder;
import com.example.tts_in_spring.player.dto.PlayerHostResponse;
import com.example.tts_in_spring.team.dto.TeamRequest;
import com.example.tts_in_spring.team.dto.TeamResponse;
import com.example.tts_in_spring.team.dto.TeamResponseLite;
import com.example.tts_in_spring.team.dto.TeamsRequest;
import com.example.tts_in_spring.tournament.TournamentFinder;
import com.example.tts_in_spring.user.User;
import com.example.tts_in_spring.user.UserTestBuilder;
import com.example.tts_in_spring.user.dto.UserResponseLite;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.AssertionsForClassTypes.assertThatThrownBy;
import static org.mockito.Mockito.*;
import static org.assertj.core.api.Assertions.assertThat;

@ExtendWith(MockitoExtension.class)
public class TeamServiceTest {
    @Mock
    private TeamRepository teamRepository;

    @Mock
    private TeamMapper teamMapper;

    @Mock
    private TeamFinder teamFinder;

    @Mock
    private PlayerMapper playerMapper;

    @Mock
    private CategoryFinder categoryFinder;

    @Mock
    private TournamentFinder tournamentFinder;

    @Mock
    private PlayerService playerService;

    @InjectMocks
    private TeamService teamService;

    private TeamResponse buildTeamResponse() {
        return new TeamResponse(
                10000L,
                new CategoryResponseLite(100L, CategoryType.MEN_SINGLES, "Mens Singles", Eligibility.MALE, false),
                null,
                null
        );
    }

    private TeamRequest buildTeamRequest() {
        return new TeamRequest(CategoryTestBuilder.aCategory().build().getId());
    }

    @Test
    void getAllTeams_returnsMappedList() {
        Team team = TeamTestBuilder.aTeam().build();
        TeamResponse response = buildTeamResponse();

        when(teamRepository.findAll()).thenReturn(List.of(team));
        when(teamMapper.toResponse(team)).thenReturn(response);

        List<TeamResponse> result = teamService.getAll();

        assertThat(result).containsExactly(response);
    }

    @Test
    void getAll_whenEmpty_returnsEmptyList() {
        when(teamRepository.findAll()).thenReturn(List.of());

        assertThat(teamService.getAll()).isEmpty();
    }

    @Test
    void getById_withHost_returnsMappedResponse() {
        Team team = TeamTestBuilder.aTeam().build();
        TeamResponse response = buildTeamResponse();

        when(teamFinder.getTeamOrThrow(team.getId())).thenReturn(team);
        when(teamMapper.toResponse(team)).thenReturn(response);

        assertThat(teamService.getById(team.getId(), team.getCategory().getTournament().getHost().getId())).isEqualTo(response);
    }

    @Test
    void getById_whenPlayer_returnsMappedResponse() {
        Team team = TeamTestBuilder.aTeam().build();
        User user = UserTestBuilder.aUser().withId(2L).build();
        Player player = PlayerTestBuilder.aPlayer().withUser(user).build();
        team.setPlayers(List.of(player, PlayerTestBuilder.aPlayer().build()));

        TeamResponse response = buildTeamResponse();

        when(teamFinder.getTeamOrThrow(team.getId())).thenReturn(team);
        when(teamMapper.toResponse(team)).thenReturn(response);

        assertThat(teamService.getById(team.getId(), 2L)).isEqualTo(response);
    }

    @Test
    void getById_whenNotAuthorized_returns403() {
        Team team = TeamTestBuilder.aTeam().build();

        when(teamFinder.getTeamOrThrow(team.getId())).thenReturn(team);

        assertThatThrownBy(() -> teamService.getById(team.getId(), 3L))
                .isInstanceOf(ForbiddenException.class);
    }

    @Test
    void create_whenHost_savesAndReturnsMappedLite() {
        TeamRequest request = buildTeamRequest();

        Team saved = TeamTestBuilder.aTeam().build();
        TeamResponseLite lite = new TeamResponseLite(10000L);

        when(categoryFinder.getCategoryOrThrow(request.categoryId())).thenReturn(saved.getCategory());
        when(teamMapper.toEntity(request)).thenReturn(saved);
        when(teamRepository.save(any(Team.class))).thenReturn(saved);
        when(teamMapper.toResponseLite(saved)).thenReturn(lite);

        assertThat(teamService.create(request, saved.getCategory().getTournament().getHost().getId())).isEqualTo(lite);
    }

    @Test
    void create_whenNotHost_throws403() {
        TeamRequest request = buildTeamRequest();

        Team team = TeamTestBuilder.aTeam().build();

        when(categoryFinder.getCategoryOrThrow(request.categoryId())).thenReturn(team.getCategory());

        assertThatThrownBy(() -> teamService.create(request, 3L))
                .isInstanceOf(ForbiddenException.class);

        verify(teamRepository, never()).save(any());
        verifyNoInteractions(teamMapper);
    }

    private void playerResponseInvocation() {
        when(playerMapper.toHostResponse(any(Player.class)))
                .thenAnswer(invocation -> {
                    Player player = invocation.getArgument(0);
                    return new PlayerHostResponse(
                            player.getId(),
                            new PlayerDetailsHostResponse(
                                    player.getPlayerDetails().getId(),
                                    player.getPlayerDetails().isMale(),
                                    player.getPlayerDetails().isSeeded(),
                                    player.getPlayerDetails().getRank(),
                                    new UserResponseLite(
                                            player.getPlayerDetails().getUser().getId(),
                                            player.getPlayerDetails().getUser().getFirstName(),
                                            player.getPlayerDetails().getUser().getLastName()
                                    )
                            ),
                            null,
                            new CategoryResponseLite(
                                    player.getCategory().getId(),
                                    player.getCategory().getCategoryType(),
                                    player.getCategory().getCategoryType().getDisplayName(),
				                    player.getCategory().getCategoryType().getEligibility(),
                                    player.getCategory().isDoubles()
                            )
                    );
                });
    }

    @Test
    void generate_forDoubles_returnsExpected() {
        Category category = CategoryTestBuilder.aCategory().withName(CategoryType.MEN_DOUBLES).build();

        for (long i = 1; i <= 16; i++) {
            Player player = PlayerTestBuilder.aPlayer().withId(i).build();
            player.getPlayerDetails().setSeeded(true);
            category.getPlayers().add(player);
        }
        for (long i = 17; i <= 32; i++) {
            Player player = PlayerTestBuilder.aPlayer().withId(i).build();
            category.getPlayers().add(player);
        }

        when(categoryFinder.getCategoryOrThrow(category.getId())).thenReturn(category);
        playerResponseInvocation();

        List<List<PlayerHostResponse>> teams = teamService.generate(
                category.getId(),
                category.getTournament().getHost().getId()
        );

        assertThat(teams.size()).isEqualTo(16);
        for (List<PlayerHostResponse> team : teams) {
            assertThat(team.size()).isEqualTo(2);
            List<PlayerHostResponse> seeded = team.stream().filter(p -> p.playerDetails().seeded()).toList();
            List<PlayerHostResponse> nonSeeded = team.stream().filter(p -> !p.playerDetails().seeded()).toList();
            assertThat(seeded.size()).isEqualTo(1);
            assertThat(nonSeeded.size()).isEqualTo(1);
        }
    }

    @Test
    void generate_forMixed_returnsExpected() {
        Category category = CategoryTestBuilder.aCategory().build();
        category.setCategoryType(CategoryType.MIXED_DOUBLES);

        for (long i = 1; i <= 8; i++) {
            Player player = PlayerTestBuilder.aPlayer().withId(i).build();
            player.getPlayerDetails().setSeeded(true);
            category.getPlayers().add(player);
        }
        for (long i = 9; i <= 16; i++) {
            Player player = PlayerTestBuilder.aPlayer().withId(i).build();
            category.getPlayers().add(player);
        }
        for (long i = 17; i <= 24; i++) {
            Player player = PlayerTestBuilder.aPlayer().withId(i).build();
            player.getPlayerDetails().setSeeded(true);
            player.getPlayerDetails().setMale(false);
            category.getPlayers().add(player);
        }
        for (long i = 25; i <= 32; i++) {
            Player player = PlayerTestBuilder.aPlayer().withId(i).build();
            player.getPlayerDetails().setMale(false);
            category.getPlayers().add(player);
        }

        when(categoryFinder.getCategoryOrThrow(category.getId())).thenReturn(category);
        playerResponseInvocation();

        List<List<PlayerHostResponse>> teams = teamService.generate(
                category.getId(),
                category.getTournament().getHost().getId()
        );

        assertThat(teams.size()).isEqualTo(16);
        for (List<PlayerHostResponse> team : teams) {
            assertThat(team.size()).isEqualTo(2);
            List<PlayerHostResponse> seeded = team.stream().filter(p -> p.playerDetails().seeded()).toList();
            List<PlayerHostResponse> nonSeeded = team.stream().filter(p -> !p.playerDetails().seeded()).toList();
            List<PlayerHostResponse> male = team.stream().filter(p -> p.playerDetails().male()).toList();
            List<PlayerHostResponse> female = team.stream().filter(p -> !p.playerDetails().male()).toList();
            assertThat(seeded.size()).isEqualTo(1);
            assertThat(nonSeeded.size()).isEqualTo(1);
            assertThat(male.size()).isEqualTo(1);
            assertThat(female.size()).isEqualTo(1);
        }
    }

    private Category buildDoublesCategoryWithPlayers(int playerCount) {
        Category category = CategoryTestBuilder.aCategory().withName(CategoryType.MEN_DOUBLES).build();

        for (long i = 1; i <= playerCount; i++) {
            category.getPlayers().add(PlayerTestBuilder.aPlayer().withId(i).withCategory(category).build());
        }

        return category;
    }

    @Test
    void save_withValidPairs_createsTeamsAndAssignsPlayers() {
        Category category = buildDoublesCategoryWithPlayers(4);
        Long hostId = category.getTournament().getHost().getId();

        when(categoryFinder.getCategoryOrThrow(category.getId())).thenReturn(category);
        when(teamMapper.toEntity(any(TeamRequest.class))).thenAnswer(invocation -> new Team());
        when(teamRepository.save(any(Team.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(teamRepository.saveAll(anyList())).thenAnswer(invocation -> invocation.getArgument(0));

        List<TeamResponse> result = teamService.save(category.getId(), new TeamsRequest(List.of(List.of(1L, 3L), List.of(2L, 4L))), hostId);

        assertThat(result).hasSize(2);
        verify(teamRepository, times(2)).save(any(Team.class));

        ArgumentCaptor<List<Team>> savedTeams = ArgumentCaptor.forClass(List.class);
        verify(teamRepository).saveAll(savedTeams.capture());
        verify(teamMapper, times(2)).toResponse(any(Team.class));
        assertThat(savedTeams.getValue()).extracting(team -> team.getPlayers().stream().map(Player::getId).toList())
                .containsExactly(List.of(1L, 3L), List.of(2L, 4L));
        for (long playerId = 1; playerId <= 4; playerId++) {
            verify(playerService).addTeam(eq(playerId), any(AddTeamRequest.class));
        }
    }

    @Test
    void save_whenPlayerIsNotInCategory_throwsAndSavesNothing() {
        Category category = buildDoublesCategoryWithPlayers(4);

        when(categoryFinder.getCategoryOrThrow(category.getId())).thenReturn(category);

        assertThatThrownBy(() -> teamService.save(
                category.getId(),
                new TeamsRequest(List.of(List.of(1L, 2L), List.of(3L, 99L))),
                category.getTournament().getHost().getId()
        )).isInstanceOf(TeamGenerationException.class).hasMessage("Player 99 is not in this category");

        verify(teamRepository, never()).save(any());
        verifyNoInteractions(playerService);
    }

    @Test
    void save_whenPlayerAppearsTwice_throwsAndSavesNothing() {
        Category category = buildDoublesCategoryWithPlayers(4);

        when(categoryFinder.getCategoryOrThrow(category.getId())).thenReturn(category);

        assertThatThrownBy(() -> teamService.save(
                category.getId(),
                new TeamsRequest(List.of(List.of(1L, 2L), List.of(2L, 3L))),
                category.getTournament().getHost().getId()
        )).isInstanceOf(TeamGenerationException.class).hasMessage("Player 2 appears in more than one team");

        verify(teamRepository, never()).save(any());
        verifyNoInteractions(playerService);
    }

    @Test
    void save_whenPlayerPairedWithThemselves_throwsAndSavesNothing() {
        Category category = buildDoublesCategoryWithPlayers(4);

        when(categoryFinder.getCategoryOrThrow(category.getId())).thenReturn(category);

        assertThatThrownBy(() -> teamService.save(
                category.getId(),
                new TeamsRequest(List.of(List.of(1L, 1L), List.of(2L, 3L))),
                category.getTournament().getHost().getId()
        )).isInstanceOf(TeamGenerationException.class).hasMessage("Player 1 appears in more than one team");

        verify(teamRepository, never()).save(any());
    }

    @Test
    void save_whenPlayerAlreadyHasTeam_throwsAndSavesNothing() {
        Category category = buildDoublesCategoryWithPlayers(4);
        category.getPlayers().get(2).setTeam(TeamTestBuilder.aTeam().withCategory(category).build());

        when(categoryFinder.getCategoryOrThrow(category.getId())).thenReturn(category);

        assertThatThrownBy(() -> teamService.save(
                category.getId(),
                new TeamsRequest(List.of(List.of(1L, 2L), List.of(3L, 4L))),
                category.getTournament().getHost().getId()
        )).isInstanceOf(TeamGenerationException.class).hasMessage("Player 3 is already part of a team");

        verify(teamRepository, never()).save(any());
        verifyNoInteractions(playerService);
    }

    @Test
    void save_withWrongNumberOfTeams_throwsAndSavesNothing() {
        Category category = buildDoublesCategoryWithPlayers(4);

        when(categoryFinder.getCategoryOrThrow(category.getId())).thenReturn(category);

        assertThatThrownBy(() -> teamService.save(
                category.getId(),
                new TeamsRequest(List.of(List.of(1L, 2L))),
                category.getTournament().getHost().getId()
        )).isInstanceOf(TeamGenerationException.class).hasMessage("Incorrect number of teams");

        verify(teamRepository, never()).save(any());
    }

    private Category buildMixedCategory() {
        Category category = CategoryTestBuilder.aCategory().withName(CategoryType.MIXED_DOUBLES).build();

        for (long i = 1; i <= 4; i++) {
            Player player = PlayerTestBuilder.aPlayer().withId(i).withCategory(category).build();
            player.getPlayerDetails().setMale(i <= 2); // 1, 2 men; 3, 4 women
            category.getPlayers().add(player);
        }

        return category;
    }

    @Test
    void save_forMixed_whenPairIsSameGender_throwsAndSavesNothing() {
        Category category = buildMixedCategory();

        when(categoryFinder.getCategoryOrThrow(category.getId())).thenReturn(category);

        assertThatThrownBy(() -> teamService.save(
                category.getId(),
                new TeamsRequest(List.of(List.of(1L, 2L), List.of(3L, 4L))),
                category.getTournament().getHost().getId()
        )).isInstanceOf(TeamGenerationException.class)
                .hasMessage("Players 1 and 2 must be one man and one woman for Mixed Doubles");

        verify(teamRepository, never()).save(any());
        verifyNoInteractions(playerService);
    }

    @Test
    void save_forMixed_whenEachPairIsOneManOneWoman_saves() {
        Category category = buildMixedCategory();

        when(categoryFinder.getCategoryOrThrow(category.getId())).thenReturn(category);
        when(teamMapper.toEntity(any(TeamRequest.class))).thenAnswer(invocation -> new Team());
        when(teamRepository.save(any(Team.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(teamRepository.saveAll(anyList())).thenAnswer(invocation -> invocation.getArgument(0));

        teamService.save(category.getId(), new TeamsRequest(List.of(List.of(1L, 3L), List.of(4L, 2L))), category.getTournament().getHost().getId());

        verify(teamRepository, times(2)).save(any(Team.class));
    }

    @Test
    void save_forNonMixedDoubles_allowsSameGenderPairs() {
        Category category = buildDoublesCategoryWithPlayers(4);

        when(categoryFinder.getCategoryOrThrow(category.getId())).thenReturn(category);
        when(teamMapper.toEntity(any(TeamRequest.class))).thenAnswer(invocation -> new Team());
        when(teamRepository.save(any(Team.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(teamRepository.saveAll(anyList())).thenAnswer(invocation -> invocation.getArgument(0));

        teamService.save(category.getId(), new TeamsRequest(List.of(List.of(1L, 2L), List.of(3L, 4L))), category.getTournament().getHost().getId());

        verify(teamRepository, times(2)).save(any(Team.class));
    }
}
