package com.example.tts_in_spring.tournament;

import com.example.tts_in_spring.category.Category;
import com.example.tts_in_spring.category.CategoryTestBuilder;
import com.example.tts_in_spring.category.Type;
import com.example.tts_in_spring.exception.ForbiddenException;
import com.example.tts_in_spring.exception.IllegalStageException;
import com.example.tts_in_spring.notification.NotificationService;
import com.example.tts_in_spring.player.PlayerTestBuilder;
import com.example.tts_in_spring.player.Player;
import com.example.tts_in_spring.tournament.dto.ValidateResponse;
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

    Category buildCategoryToValidate(int playerN, int maleN, boolean doubles, Type name) {
        Category category = CategoryTestBuilder.aCategory().build();
        category.setName(name);
        category.setDoubles(doubles);

        for (long i = 1L; i <= maleN; i++) {
            Player player = PlayerTestBuilder.aPlayer().withId(i).build();
            category.getPlayers().add(player);
        }

        for (long i = maleN + 1; i <= playerN; i++) {
            Player player = PlayerTestBuilder.aPlayer().withId(i).build();
            player.setMale(false);
            category.getPlayers().add(player);
        }

        return category;
    }

    @Test
    void validate_whenValidAllCategories_returnsValidResponse() {
        Tournament tournament = TournamentTestBuilder.aTournament().build();
        Category maleSingles = buildCategoryToValidate(4, 4, false, Type.MEN_SINGLES);
        Category femaleSingles = buildCategoryToValidate(4, 0, false, Type.WOMEN_SINGLES);
        Category maleDoubles = buildCategoryToValidate(8, 8, true, Type.MEN_DOUBLES);
        Category femaleDoubles = buildCategoryToValidate(8, 0, true, Type.WOMEN_DOUBLES);
        Category mixDoubles = buildCategoryToValidate(16, 8, true, Type.MIXED_DOUBLES);
        tournament.setCategories(List.of(maleSingles, femaleSingles, maleDoubles, femaleDoubles, mixDoubles));

        ValidateResponse response = new ValidateResponse(true, true, true, true);

        when(tournamentFinder.getTournamentOrThrow(tournament.getId())).thenReturn(tournament);

        assertThat(tournamentStageService.validate(tournament.getId(), tournament.getHost().getId())).isEqualTo(response);
    }

    @Test
    void validate_whenInvalidAllCategories_returnsInvalidResponse() {
        Tournament tournament = TournamentTestBuilder.aTournament().build();
        Category maleSingles = buildCategoryToValidate(9, 9, false, Type.MEN_SINGLES);
        Category femaleSingles = buildCategoryToValidate(3, 0, false, Type.WOMEN_SINGLES);
        Category maleDoubles = buildCategoryToValidate(9, 9, true, Type.MEN_DOUBLES);
        Category femaleDoubles = buildCategoryToValidate(6, 0, true, Type.WOMEN_DOUBLES);
        Category mixDoubles = buildCategoryToValidate(18, 8, true, Type.MIXED_DOUBLES);
        tournament.setCategories(List.of(maleSingles, femaleSingles, maleDoubles, femaleDoubles, mixDoubles));

        ValidateResponse response = new ValidateResponse(false, false, false, false);

        when(tournamentFinder.getTournamentOrThrow(tournament.getId())).thenReturn(tournament);

        assertThat(tournamentStageService.validate(tournament.getId(), tournament.getHost().getId())).isEqualTo(response);
    }

    @Test
    void validate_whenValidSingleCategory_returnsValidResponse() {
        Tournament tournament = TournamentTestBuilder.aTournament().build();
        Category maleSingles = buildCategoryToValidate(9, 9, false, Type.MEN_SINGLES);
        tournament.getCategories().add(maleSingles);

        ValidateResponse response = new ValidateResponse(true, true, true, true);

        when(tournamentFinder.getTournamentOrThrow(tournament.getId())).thenReturn(tournament);

        assertThat(tournamentStageService.validate(tournament.getId(), tournament.getHost().getId())).isEqualTo(response);
    }

    @Test
    void validate_whenInvalidSingleCategory_returnsInvalidResponse() {
        Tournament tournament = TournamentTestBuilder.aTournament().build();
        Category mixDoubles = buildCategoryToValidate(18, 8, true, Type.MIXED_DOUBLES);
        tournament.getCategories().add(mixDoubles);

        ValidateResponse response = new ValidateResponse(true, true, true, false);

        when(tournamentFinder.getTournamentOrThrow(tournament.getId())).thenReturn(tournament);

        assertThat(tournamentStageService.validate(tournament.getId(), tournament.getHost().getId())).isEqualTo(response);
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
        assertThat(tournament.isFinishedEarly()).isFalse();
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

        assertThat(tournament.getStage()).isEqualTo(Stage.DRAW);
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
        assertThat(tournament.isFinishedEarly()).isTrue();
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

        assertThat(tournament.isFinishedEarly()).isFalse();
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
