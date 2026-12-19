package com.example.tts_in_spring.category;

import com.example.tts_in_spring.category.dto.CategoryHostResponse;
import com.example.tts_in_spring.category.dto.CategoryRequest;
import com.example.tts_in_spring.category.dto.CategoryResponse;
import com.example.tts_in_spring.category.dto.CategoryResponseLite;
import com.example.tts_in_spring.exception.ForbiddenException;
import com.example.tts_in_spring.exception.IllegalStageException;
import com.example.tts_in_spring.player.Player;
import com.example.tts_in_spring.player.PlayerFinder;
import com.example.tts_in_spring.player.PlayerTestBuilder;
import com.example.tts_in_spring.tournament.Stage;
import com.example.tts_in_spring.tournament.TournamentFinder;
import com.example.tts_in_spring.tournament.TournamentTestBuilder;
import com.example.tts_in_spring.tournament_contact.TournamentContactService;
import com.example.tts_in_spring.user.UserTestBuilder;
import com.example.tts_in_spring.tournament.dto.TournamentResponseLite;
import com.example.tts_in_spring.tournament.Tournament;
import com.example.tts_in_spring.user.User;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class CategoryServiceTest {
    @Mock
    private CategoryRepository categoryRepository;

    @Mock
    private CategoryMapper categoryMapper;

    @Mock
    private CategoryFinder categoryFinder;

    @Mock
    private TournamentFinder tournamentFinder;

    @Mock
    private PlayerFinder playerFinder;

    @Mock
    private TournamentContactService tournamentContactService;

    @InjectMocks
    private CategoryService categoryService;

    private CategoryResponse buildCategoryResponse() {
        return new CategoryResponse(
                100L,
                CategoryType.MEN_SINGLES,
                "Mens Singles",
		        Eligibility.MALE,
                false,
                new TournamentResponseLite(10L, "Test Tournament", Stage.REGISTRATION, false, Instant.now()),
                null,
                null
        );
    }

    private CategoryRequest buildCategoryRequest() {
        return new CategoryRequest(CategoryType.MEN_SINGLES, TournamentTestBuilder.aTournament().build().getId());
    }

    private Category buildCategoryWithTournamentAndPlayers(Tournament tournament, User user) {
        Player player = PlayerTestBuilder.aPlayer().withUser(user).build();

        Category category = CategoryTestBuilder.aCategory().withTournament(tournament).build();
        category.setPlayers(List.of(player));

        return category;
    }

    @Test
    void getAll_returnsMappedList() {
        Category category = CategoryTestBuilder.aCategory().build();
        CategoryResponse response = buildCategoryResponse();

        when(categoryRepository.findAll()).thenReturn(List.of(category));
        when(categoryMapper.toResponse(category)).thenReturn(response);

        List<CategoryResponse> result = categoryService.getAll();

        assertThat(result).containsExactly(response);
    }

    @Test
    void getAll_whenEmpty_returnsEmptyList() {
        when(categoryRepository.findAll()).thenReturn(List.of());

        assertThat(categoryService.getAll()).isEmpty();
    }

    @Test
    void getById_withPlayer_returnsMappedResponse() {
        User currentUser = UserTestBuilder.aUser().build();

        Tournament tournament = TournamentTestBuilder.aTournament().build();
        Category category = buildCategoryWithTournamentAndPlayers(tournament, currentUser);
        CategoryResponse response = buildCategoryResponse();

        when(categoryFinder.getCategoryOrThrow(category.getId())).thenReturn(category);
        when(categoryFinder.canView(category, category.getTournament().getHost().getId())).thenReturn(true);
        when(categoryMapper.toResponse(category)).thenReturn(response);

        assertThat(categoryService.getById(category.getId(), currentUser.getId())).isEqualTo(response);
    }

    @Test
    void getById_withHost_returnsMappedResponse() {
        Category category = CategoryTestBuilder.aCategory().build();
        CategoryResponse response = buildCategoryResponse();

        when(categoryFinder.getCategoryOrThrow(category.getId())).thenReturn(category);
        when(categoryFinder.canView(category, category.getTournament().getHost().getId())).thenReturn(true);
        when(categoryMapper.toResponse(category)).thenReturn(response);

        assertThat(categoryService.getById(category.getId(), category.getTournament().getHost().getId())).isEqualTo(response);
    }

    @Test
    void create_savesAndReturnsMappedLite() {
        CategoryRequest request = buildCategoryRequest();

        Category saved = CategoryTestBuilder.aCategory().build();
        CategoryResponseLite lite = new CategoryResponseLite(
                100L,
                CategoryType.MEN_SINGLES,
                "Mens Singles",
		        Eligibility.MALE,
                false
        );

        when(tournamentFinder.getTournamentOrThrow(request.tournamentId())).thenReturn(saved.getTournament());
        when(categoryMapper.toEntity(request)).thenReturn(saved);
        when(categoryRepository.save(any(Category.class))).thenReturn(saved);
        when(categoryMapper.toResponseLite(saved)).thenReturn(lite);

        assertThat(categoryService.create(request, saved.getTournament().getHost().getId())).isEqualTo(lite);
    }

    @Test
    void create_inRegistrationClosed_checksBothRegistrationStagesAndSaves() {
        Tournament tournament = TournamentTestBuilder.aTournament().withStage(Stage.REGISTRATION_CLOSED).build();
        CategoryRequest request = new CategoryRequest(CategoryType.MEN_SINGLES, tournament.getId());
        Category saved = CategoryTestBuilder.aCategory().withTournament(tournament).build();
        CategoryResponseLite lite = new CategoryResponseLite(100L, CategoryType.MEN_SINGLES, "Mens Singles", Eligibility.MALE, false);

        when(tournamentFinder.getTournamentOrThrow(request.tournamentId())).thenReturn(tournament);
        when(categoryMapper.toEntity(request)).thenReturn(saved);
        when(categoryRepository.save(any(Category.class))).thenReturn(saved);
        when(categoryMapper.toResponseLite(saved)).thenReturn(lite);

        assertThat(categoryService.create(request, tournament.getHost().getId())).isEqualTo(lite);
        verify(tournamentFinder).assertStageIn(Stage.REGISTRATION_CLOSED, Stage.REGISTRATION, Stage.REGISTRATION_CLOSED);
    }

    @Test
    void create_whenStageIsRejected_doesNotSave() {
        Tournament tournament = TournamentTestBuilder.aTournament().withStage(Stage.DRAW).build();
        CategoryRequest request = new CategoryRequest(CategoryType.MEN_SINGLES, tournament.getId());

        when(tournamentFinder.getTournamentOrThrow(request.tournamentId())).thenReturn(tournament);
        doThrow(new IllegalStageException("Invalid stage"))
                .when(tournamentFinder).assertStageIn(Stage.DRAW, Stage.REGISTRATION, Stage.REGISTRATION_CLOSED);

        assertThatThrownBy(() -> categoryService.create(request, tournament.getHost().getId()))
                .isInstanceOf(IllegalStageException.class);
        verify(categoryRepository, never()).save(any());
    }

    @Test
    void delete_inRegistrationClosed_checksBothRegistrationStagesAndDeletes() {
        Tournament tournament = TournamentTestBuilder.aTournament().withStage(Stage.REGISTRATION_CLOSED).build();
        Category category = CategoryTestBuilder.aCategory().withTournament(tournament).build();

        when(categoryFinder.getCategoryOrThrow(category.getId())).thenReturn(category);
        when(categoryRepository.countByTournamentId(tournament.getId())).thenReturn(2L);

        categoryService.delete(category.getId(), tournament.getHost().getId());

        verify(tournamentFinder).assertStageIn(Stage.REGISTRATION_CLOSED, Stage.REGISTRATION, Stage.REGISTRATION_CLOSED);
        verify(categoryRepository).delete(category);
    }

    @Test
    void delete_whenStageIsRejected_doesNotDelete() {
        Tournament tournament = TournamentTestBuilder.aTournament().withStage(Stage.DRAW).build();
        Category category = CategoryTestBuilder.aCategory().withTournament(tournament).build();

        when(categoryFinder.getCategoryOrThrow(category.getId())).thenReturn(category);
        doThrow(new IllegalStageException("Invalid stage"))
                .when(tournamentFinder).assertStageIn(Stage.DRAW, Stage.REGISTRATION, Stage.REGISTRATION_CLOSED);

        assertThatThrownBy(() -> categoryService.delete(category.getId(), tournament.getHost().getId()))
                .isInstanceOf(IllegalStageException.class);
        verify(categoryRepository, never()).delete(any());
        verify(tournamentContactService, never()).deleteAllByTournamentAndUsers(any(), any());
    }

    @Test
    void delete_removesContactsOnlyForUsersWithNoOtherCategoryInTournament() {
        Tournament tournament = TournamentTestBuilder.aTournament().withStage(Stage.REGISTRATION).build();
        Category category = CategoryTestBuilder.aCategory().withTournament(tournament).build();
        User onlyThisCategory = UserTestBuilder.aUser().withId(11L).build();
        User alsoInAnotherCategory = UserTestBuilder.aUser().withId(12L).build();
        category.setPlayers(List.of(
                PlayerTestBuilder.aPlayer().withUser(onlyThisCategory).withCategory(category).build(),
                PlayerTestBuilder.aPlayer().withUser(alsoInAnotherCategory).withCategory(category).build()
        ));

        when(categoryFinder.getCategoryOrThrow(category.getId())).thenReturn(category);
        when(categoryRepository.countByTournamentId(tournament.getId())).thenReturn(2L);
        when(playerFinder.isPlayerInOtherCategory(11L, tournament.getId(), category.getId())).thenReturn(false);
        when(playerFinder.isPlayerInOtherCategory(12L, tournament.getId(), category.getId())).thenReturn(true);

        categoryService.delete(category.getId(), tournament.getHost().getId());

        verify(categoryRepository).delete(category);
        verify(tournamentContactService).deleteAllByTournamentAndUsers(tournament.getId(), List.of(11L));
    }

    @Test
    void delete_whenEveryPlayerIsInAnotherCategory_removesNoContacts() {
        Tournament tournament = TournamentTestBuilder.aTournament().withStage(Stage.REGISTRATION).build();
        Category category = CategoryTestBuilder.aCategory().withTournament(tournament).build();
        User user = UserTestBuilder.aUser().withId(11L).build();
        category.setPlayers(List.of(PlayerTestBuilder.aPlayer().withUser(user).withCategory(category).build()));

        when(categoryFinder.getCategoryOrThrow(category.getId())).thenReturn(category);
        when(categoryRepository.countByTournamentId(tournament.getId())).thenReturn(2L);
        when(playerFinder.isPlayerInOtherCategory(11L, tournament.getId(), category.getId())).thenReturn(true);

        categoryService.delete(category.getId(), tournament.getHost().getId());

        verify(categoryRepository).delete(category);
        verify(tournamentContactService).deleteAllByTournamentAndUsers(tournament.getId(), List.of());
    }

    @Test
    void getByIdForHost_whenHost_returnsHostResponse() {
        Category category = CategoryTestBuilder.aCategory().build();
        Long hostId = category.getTournament().getHost().getId();
        CategoryHostResponse response = new CategoryHostResponse(
                100L, CategoryType.MEN_SINGLES, "Men's Singles", Eligibility.MALE, false, null, List.of(), List.of()
        );

        when(categoryFinder.getCategoryOrThrow(category.getId())).thenReturn(category);
        when(categoryMapper.toHostResponse(category)).thenReturn(response);

        assertThat(categoryService.getByIdForHost(category.getId(), hostId)).isEqualTo(response);
        verify(categoryFinder).assertHost(category, hostId);
    }

    @Test
    void getByIdForHost_whenNotHost_throwsAndDoesNotMap() {
        Category category = CategoryTestBuilder.aCategory().build();

        when(categoryFinder.getCategoryOrThrow(category.getId())).thenReturn(category);
        doThrow(new ForbiddenException()).when(categoryFinder).assertHost(category, 999L);

        assertThatThrownBy(() -> categoryService.getByIdForHost(category.getId(), 999L))
                .isInstanceOf(ForbiddenException.class);
        verify(categoryMapper, never()).toHostResponse(any());
    }
}
