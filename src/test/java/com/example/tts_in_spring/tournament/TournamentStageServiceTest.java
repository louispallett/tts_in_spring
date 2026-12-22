package com.example.tts_in_spring.tournament;

import com.example.tts_in_spring.category.Category;
import com.example.tts_in_spring.category.CategoryTestBuilder;
import com.example.tts_in_spring.category.CategoryType;
import com.example.tts_in_spring.exception.ForbiddenException;
import com.example.tts_in_spring.exception.IllegalStageException;
import com.example.tts_in_spring.notification.NotificationService;
import com.example.tts_in_spring.player.PlayerTestBuilder;
import com.example.tts_in_spring.player.Player;
import com.example.tts_in_spring.tournament.dto.CategoryValidation;
import com.example.tts_in_spring.tournament.dto.ValidateResponse;
import com.example.tts_in_spring.tournament.dto.ValidationProblem;
import com.example.tts_in_spring.tournament.dto.ValidationRule;
import com.example.tts_in_spring.tournament_contact.TournamentContactService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class TournamentStageServiceTest {
    @Mock
    private TournamentFinder tournamentFinder;

    @Mock
    private TournamentRepository tournamentRepository;

    @Mock
    private TournamentMapper tournamentMapper;

    @Mock
    private NotificationService notificationService;

    @Mock
    private TournamentContactService tournamentContactService;

    @InjectMocks
    private TournamentStageService tournamentStageService;

    Category buildCategoryToValidate(int playerN, int maleN, CategoryType name) {
        Category category = CategoryTestBuilder.aCategory().build();
        category.setCategoryType(name);

        for (long i = 1L; i <= maleN; i++) {
            Player player = PlayerTestBuilder.aPlayer().withId(i).build();
            category.getPlayers().add(player);
        }

        for (long i = maleN + 1; i <= playerN; i++) {
            Player player = PlayerTestBuilder.aPlayer().withId(i).build();
            player.getPlayerDetails().setMale(false);
            category.getPlayers().add(player);
        }

        return category;
    }

    private static List<ValidationRule> rulesOf(CategoryValidation validation) {
        return validation.problems().stream().map(ValidationProblem::rule).toList();
    }

    @Test
    void validate_whenValidAllCategories_returnsValidResponse() {
        Tournament tournament = TournamentTestBuilder.aTournament().build();
        Category maleSingles = buildCategoryToValidate(4, 4, CategoryType.MEN_SINGLES);
        Category femaleSingles = buildCategoryToValidate(4, 0, CategoryType.WOMEN_SINGLES);
        Category maleDoubles = buildCategoryToValidate(8, 8, CategoryType.MEN_DOUBLES);
        Category femaleDoubles = buildCategoryToValidate(8, 0, CategoryType.WOMEN_DOUBLES);
        Category mixDoubles = buildCategoryToValidate(16, 8, CategoryType.MIXED_DOUBLES);
        tournament.setCategories(List.of(maleSingles, femaleSingles, maleDoubles, femaleDoubles, mixDoubles));

        when(tournamentFinder.getTournamentOrThrow(tournament.getId())).thenReturn(tournament);

        ValidateResponse response = tournamentStageService.validate(tournament.getId(), tournament.getHost().getId());

        assertThat(response.valid()).isTrue();
        assertThat(response.categories()).hasSize(5);
        assertThat(response.categories()).allSatisfy(category -> {
            assertThat(category.valid()).isTrue();
            assertThat(category.problems()).isEmpty();
        });
    }

    @Test
    void validate_whenInvalidAllCategories_returnsInvalidResponse() {
        Tournament tournament = TournamentTestBuilder.aTournament().build();
        Category maleSingles = buildCategoryToValidate(9, 9, CategoryType.MEN_SINGLES);
        Category femaleSingles = buildCategoryToValidate(3, 0,  CategoryType.WOMEN_SINGLES);
        Category maleDoubles = buildCategoryToValidate(9, 9,  CategoryType.MEN_DOUBLES);
        Category femaleDoubles = buildCategoryToValidate(6, 0,  CategoryType.WOMEN_DOUBLES);
        Category mixDoubles = buildCategoryToValidate(18, 8, CategoryType.MIXED_DOUBLES);
        tournament.setCategories(List.of(maleSingles, femaleSingles, maleDoubles, femaleDoubles, mixDoubles));

        when(tournamentFinder.getTournamentOrThrow(tournament.getId())).thenReturn(tournament);

        ValidateResponse response = tournamentStageService.validate(tournament.getId(), tournament.getHost().getId());

        assertThat(response.valid()).isFalse();
        assertThat(response.categories()).extracting(CategoryValidation::type).containsExactly(
                CategoryType.MEN_SINGLES,
                CategoryType.WOMEN_SINGLES,
                CategoryType.MEN_DOUBLES,
                CategoryType.WOMEN_DOUBLES,
                CategoryType.MIXED_DOUBLES
        );
        assertThat(response.categories()).extracting(CategoryValidation::valid)
                .containsExactly(true, false, false, false, false);
        assertThat(rulesOf(response.categories().get(0))).isEmpty();
        assertThat(rulesOf(response.categories().get(1))).containsExactly(ValidationRule.SINGLES_MIN_PLAYERS);
        assertThat(rulesOf(response.categories().get(2))).containsExactly(ValidationRule.DOUBLES_EVEN_PLAYERS);
        assertThat(rulesOf(response.categories().get(3))).containsExactly(ValidationRule.DOUBLES_MIN_PLAYERS);
        assertThat(rulesOf(response.categories().get(4))).containsExactly(ValidationRule.MIXED_GENDER_BALANCE);
    }

    @Test
    void validate_whenValidSingleCategory_returnsValidResponse() {
        Tournament tournament = TournamentTestBuilder.aTournament().build();
        Category maleSingles = buildCategoryToValidate(9, 9, CategoryType.MEN_SINGLES);
        tournament.getCategories().add(maleSingles);

        when(tournamentFinder.getTournamentOrThrow(tournament.getId())).thenReturn(tournament);

        ValidateResponse response = tournamentStageService.validate(tournament.getId(), tournament.getHost().getId());

        assertThat(response.valid()).isTrue();
        assertThat(response.categories()).singleElement().satisfies(category -> {
            assertThat(category.valid()).isTrue();
            assertThat(category.playerCount()).isEqualTo(9);
            assertThat(category.problems()).isEmpty();
        });
    }

    @Test
    void validate_whenInvalidSingleCategory_returnsInvalidResponse() {
        Tournament tournament = TournamentTestBuilder.aTournament().build();
        Category mixDoubles = buildCategoryToValidate(18, 8,  CategoryType.MIXED_DOUBLES);
        tournament.getCategories().add(mixDoubles);

        when(tournamentFinder.getTournamentOrThrow(tournament.getId())).thenReturn(tournament);

        ValidateResponse response = tournamentStageService.validate(tournament.getId(), tournament.getHost().getId());

        assertThat(response.valid()).isFalse();
        assertThat(response.categories()).singleElement().satisfies(category -> {
            assertThat(category.categoryId()).isEqualTo(mixDoubles.getId());
            assertThat(category.name()).isEqualTo("Mixed Doubles");
            assertThat(category.playerCount()).isEqualTo(18);
            assertThat(category.maleCount()).isEqualTo(8);
            assertThat(category.femaleCount()).isEqualTo(10);
            assertThat(category.valid()).isFalse();
            assertThat(category.problems()).singleElement().satisfies(problem -> {
                assertThat(problem.rule()).isEqualTo(ValidationRule.MIXED_GENDER_BALANCE);
                assertThat(problem.message()).isEqualTo("Mixed Doubles has 8 male and 10 female players. It needs the same number of each.");
            });
        });
    }

    @Test
    void validate_whenDoublesBreaksTwoRules_reportsBothForThatCategory() {
        Tournament tournament = TournamentTestBuilder.aTournament().build();
        tournament.getCategories().add(buildCategoryToValidate(5, 5, CategoryType.MEN_DOUBLES));

        when(tournamentFinder.getTournamentOrThrow(tournament.getId())).thenReturn(tournament);

        ValidateResponse response = tournamentStageService.validate(tournament.getId(), tournament.getHost().getId());

        assertThat(response.valid()).isFalse();
        assertThat(rulesOf(response.categories().get(0)))
                .containsExactly(ValidationRule.DOUBLES_MIN_PLAYERS, ValidationRule.DOUBLES_EVEN_PLAYERS);
        assertThat(response.categories().get(0).problems().get(0).message())
                .isEqualTo("Men's Doubles has 5 players. Doubles categories need at least 8.");
    }

    @Test
    void validate_whenOpenDoublesHasUnequalGenders_isValid() {
        Tournament tournament = TournamentTestBuilder.aTournament().build();
        tournament.getCategories().add(buildCategoryToValidate(8, 6, CategoryType.OPEN_DOUBLES));

        when(tournamentFinder.getTournamentOrThrow(tournament.getId())).thenReturn(tournament);

        ValidateResponse response = tournamentStageService.validate(tournament.getId(), tournament.getHost().getId());

        assertThat(response.valid()).isTrue();
        assertThat(response.categories().get(0).problems()).isEmpty();
    }

    @Test
    void nextStage_fromRegistrationClosed_whenACategoryIsInvalid_throwsAndStaysInStage() {
        Tournament tournament = TournamentTestBuilder.aTournament().withStage(Stage.REGISTRATION_CLOSED).build();
        tournament.getCategories().add(buildCategoryToValidate(4, 4, CategoryType.MEN_SINGLES));
        tournament.getCategories().add(buildCategoryToValidate(3, 0, CategoryType.WOMEN_SINGLES));
        tournament.getCategories().add(buildCategoryToValidate(5, 5, CategoryType.MEN_DOUBLES));

        when(tournamentFinder.getTournamentOrThrow(tournament.getId())).thenReturn(tournament);

        assertThatThrownBy(() -> tournamentStageService.nextStage(tournament.getId(), tournament.getHost().getId()))
                .isInstanceOf(IllegalStageException.class)
                .hasMessage("Tournament invalid for stage DRAW. Categories with problems: Women's Singles, Men's Doubles");
        assertThat(tournament.getStage()).isEqualTo(Stage.REGISTRATION_CLOSED);
        verify(tournamentRepository, never()).save(any());
    }

    @Test
    void nextStage_fromRegistrationClosed_whenAllCategoriesValid_movesToDraw() {
        Tournament tournament = TournamentTestBuilder.aTournament().withStage(Stage.REGISTRATION_CLOSED).build();
        tournament.getCategories().add(buildCategoryToValidate(4, 4, CategoryType.MEN_SINGLES));

        when(tournamentFinder.getTournamentOrThrow(tournament.getId())).thenReturn(tournament);
        when(tournamentRepository.save(tournament)).thenReturn(tournament);

        tournamentStageService.nextStage(tournament.getId(), tournament.getHost().getId());

        assertThat(tournament.getStage()).isEqualTo(Stage.DRAW);
    }

    @Test
    void nextStage_fromPlay_finishesNormallyAndDeletesContacts() {
        Tournament tournament = TournamentTestBuilder.aTournament().build();
        tournament.setStage(Stage.PLAY);
        Long hostId = tournament.getHost().getId();

        when(tournamentFinder.getTournamentOrThrow(tournament.getId())).thenReturn(tournament);
        when(tournamentRepository.save(tournament)).thenReturn(tournament);

        tournamentStageService.nextStage(tournament.getId(), hostId);

        assertThat(tournament.getStage()).isEqualTo(Stage.FINISHED);
        verify(notificationService).handleNotificationForStage(tournament);
        verify(notificationService, never()).handleTournamentFinishedEarlyNotification(any());
        verify(tournamentContactService).deleteAllByTournament(tournament.getId());
    }

    @Test
    void nextStage_fromRegistration_doesNotDeleteContacts() {
        Tournament tournament = TournamentTestBuilder.aTournament().build();
        Long hostId = tournament.getHost().getId();

        when(tournamentFinder.getTournamentOrThrow(tournament.getId())).thenReturn(tournament);
        when(tournamentRepository.save(tournament)).thenReturn(tournament);

        tournamentStageService.nextStage(tournament.getId(), hostId);

        assertThat(tournament.getStage()).isEqualTo(Stage.REGISTRATION_CLOSED);
        verify(notificationService).handleNotificationForStage(tournament);
        verify(tournamentContactService, never()).deleteAllByTournament(any());
    }

    @Test
    void forceFinish_whenHost_finishesEarlyAndDeletesContacts() {
        Tournament tournament = TournamentTestBuilder.aTournament().build();
        tournament.setStage(Stage.PLAY);
        Long hostId = tournament.getHost().getId();

        when(tournamentFinder.getTournamentOrThrow(tournament.getId())).thenReturn(tournament);
        when(tournamentRepository.save(tournament)).thenReturn(tournament);

        tournamentStageService.forceFinish(tournament.getId(), hostId);

        assertThat(tournament.getStage()).isEqualTo(Stage.FINISHED);
        verify(tournamentFinder).assertHost(tournament, hostId);
        verify(notificationService).handleTournamentFinishedEarlyNotification(tournament);
        verify(notificationService, never()).handleNotificationForStage(any());
        verify(tournamentContactService).deleteAllByTournament(tournament.getId());
    }

    @Test
    void forceFinish_whenAlreadyFinished_throwsAndChangesNothing() {
        Tournament tournament = TournamentTestBuilder.aTournament().build();
        tournament.setStage(Stage.FINISHED);
        Long hostId = tournament.getHost().getId();

        when(tournamentFinder.getTournamentOrThrow(tournament.getId())).thenReturn(tournament);

        assertThatThrownBy(() -> tournamentStageService.forceFinish(tournament.getId(), hostId))
                .isInstanceOf(IllegalStageException.class);

        verifyNoInteractions(notificationService, tournamentContactService, tournamentRepository);
    }

    @Test
    void forceFinish_whenNotHost_throwsAndChangesNothing() {
        Tournament tournament = TournamentTestBuilder.aTournament().build();
        tournament.setStage(Stage.PLAY);
        Long otherUserId = 3L;

        when(tournamentFinder.getTournamentOrThrow(tournament.getId())).thenReturn(tournament);
        doThrow(new ForbiddenException()).when(tournamentFinder).assertHost(tournament, otherUserId);

        assertThatThrownBy(() -> tournamentStageService.forceFinish(tournament.getId(), otherUserId))
                .isInstanceOf(ForbiddenException.class);

        assertThat(tournament.getStage()).isEqualTo(Stage.PLAY);
        verifyNoInteractions(notificationService, tournamentContactService, tournamentRepository);
    }
}
