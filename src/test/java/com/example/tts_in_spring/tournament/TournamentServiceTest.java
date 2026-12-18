package com.example.tts_in_spring.tournament;

import com.example.tts_in_spring.category.*;
import com.example.tts_in_spring.category.dto.CategoryRequest;
import com.example.tts_in_spring.category.CategoryType;
import com.example.tts_in_spring.exception.ForbiddenException;
import com.example.tts_in_spring.observer.ObserverFinder;
import com.example.tts_in_spring.player.PlayerFinder;
import com.example.tts_in_spring.player.PlayerTestBuilder;
import com.example.tts_in_spring.tournament.dto.*;
import com.example.tts_in_spring.user.*;
import com.example.tts_in_spring.player.Player;
import com.example.tts_in_spring.user.dto.UserResponseLite;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import jakarta.validation.Validation;
import jakarta.validation.ValidatorFactory;

import java.util.Set;
import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.assertj.core.api.AssertionsForClassTypes.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class TournamentServiceTest {
    @Mock
    private TournamentRepository tournamentRepository;

    @Mock
    private TournamentMapper tournamentMapper;

    @Mock
    private TournamentFinder tournamentFinder;

    @Mock
    private UserFinder userFinder;

    @Mock
    private CategoryService categoryService;

    @Mock
    private PlayerFinder playerFinder;

    @Mock
    private ObserverFinder observerFinder;

    @InjectMocks
    private TournamentService tournamentService;

    private Tournament buildTournamentWithHostAndPlayers(User host, User playerUser) {
        Player player = PlayerTestBuilder.aPlayer().withUser(playerUser).build();

        Category category = CategoryTestBuilder.aCategory().build();
        category.setPlayers(List.of(player));

        Tournament tournament = TournamentTestBuilder.aTournament().withHost(host).build();
        tournament.setCategories(List.of(category));
        return tournament;
    }

    private TournamentResponse buildTournamentResponse() {
        return new TournamentResponse(
                10L,
                "Test Tournament",
                Stage.REGISTRATION,
                "1234567",
                false,
                Instant.now(),
                new UserResponseLite(1L, "John", "Doe"),
                null,
                null
        );
    }

    private TournamentRequest buildTournamentRequest() {
        return new TournamentRequest(
                "Test Tournament",
            true,
	    Set.of(CategoryType.MEN_SINGLES)
        );
    }

    @Test
    void getAll_returnsMappedList() {
        Tournament tournament = TournamentTestBuilder.aTournament().build();
        TournamentResponse response = buildTournamentResponse();

        when(tournamentRepository.findAll()).thenReturn(List.of(tournament));
        when(tournamentMapper.toResponse(tournament)).thenReturn(response);

        List<TournamentResponse> result = tournamentService.getAll();

        assertThat(result).containsExactly(response);
    }

    @Test
    void getAll_whenEmpty_returnsEmptyList() {
        when(tournamentRepository.findAll()).thenReturn(List.of());

        assertThat(tournamentService.getAll()).isEmpty();
    }

    @Test
    void getById_whenPlayer_returnsMappedResponse() {
        User host = UserTestBuilder.aUser().build();
        User currentUser = UserTestBuilder.aUser().withId(2L).build();

        Tournament tournament = buildTournamentWithHostAndPlayers(host, currentUser);
        TournamentResponse response = buildTournamentResponse();

        when(tournamentFinder.getTournamentOrThrow(tournament.getId())).thenReturn(tournament);
        when(playerFinder.isPlayerInTournament(currentUser.getId(), tournament.getId())).thenReturn(true);
        when(tournamentMapper.toResponse(tournament)).thenReturn(response);

        assertThat(tournamentService.getById(tournament.getId(), currentUser.getId())).isEqualTo(response);
        assertThat(tournamentService.getById(tournament.getId(), currentUser.getId())).isEqualTo(response);
        // Players get the response without the join code
        verify(tournamentMapper, never()).toHostResponse(any());
    }

    @Test
    void getById_whenHost_returnsMappedResponse() {
        User host = UserTestBuilder.aUser().build();

        Tournament tournament = TournamentTestBuilder.aTournament().withHost(host).build();
        TournamentResponse response = buildTournamentResponse();

        when(tournamentFinder.getTournamentOrThrow(tournament.getId())).thenReturn(tournament);
        when(tournamentMapper.toHostResponse(tournament)).thenReturn(response);

        assertThat(tournamentService.getById(tournament.getId(), host.getId())).isEqualTo(response);
        assertThat(tournamentService.getById(tournament.getId(), host.getId())).isEqualTo(response);
        verify(tournamentMapper, never()).toResponse(any());
    }

    @Test
    void getById_whenNotAuthorised_throws403() {
        User host = UserTestBuilder.aUser().build();
        User outsider = UserTestBuilder.aUser().withId(3L).build();

        Tournament tournament = TournamentTestBuilder.aTournament().withHost(host).build();

        when(tournamentFinder.getTournamentOrThrow(tournament.getId())).thenReturn(tournament);
        when(playerFinder.isPlayerInTournament(outsider.getId(), tournament.getId())).thenReturn(false);
        when(observerFinder.isObserver(outsider.getId(), tournament.getId())).thenReturn(false);

        assertThatThrownBy(() -> tournamentService.getById(10L, outsider.getId()))
                .isInstanceOf(ForbiddenException.class)
                .hasMessage("You are not a host, player, or observer of this tournament");
    }

    @Test
    void getById_whenObserver_returnsMappedResponse() {
        User host = UserTestBuilder.aUser().build();
        User observerUser = UserTestBuilder.aUser().withId(2L).build();

        Tournament tournament = TournamentTestBuilder.aTournament().withHost(host).build();
        TournamentResponse response = buildTournamentResponse();

        when(tournamentFinder.getTournamentOrThrow(tournament.getId())).thenReturn(tournament);
        when(playerFinder.isPlayerInTournament(observerUser.getId(), tournament.getId())).thenReturn(false);
        when(observerFinder.isObserver(observerUser.getId(), tournament.getId())).thenReturn(true);
        when(tournamentMapper.toResponse(tournament)).thenReturn(response);

        assertThat(tournamentService.getById(tournament.getId(), observerUser.getId())).isEqualTo(response);
        // Observers get the response without the join code
        verify(tournamentMapper, never()).toHostResponse(any());
    }

    @Test
    void create_savesAndReturnsMappedLite() {
        TournamentRequest request = buildTournamentRequest();
        User currentUser = UserTestBuilder.aUser().build();

        Tournament saved = TournamentTestBuilder.aTournament().build();
        TournamentResponseLite lite = new TournamentResponseLite(
               10L,
               "Test Tournament",
                Stage.REGISTRATION,
                false,
                Instant.now()
        );

        when(userFinder.getUserOrThrow(currentUser.getId())).thenReturn(currentUser);
        when(tournamentMapper.toEntity(request)).thenReturn(saved);
        when(tournamentRepository.save(any(Tournament.class))).thenReturn(saved);
        when(tournamentMapper.toResponseLite(saved)).thenReturn(lite);

        assertThat(tournamentService.create(request, currentUser.getId())).isEqualTo(lite);
	verify(categoryService).create(new CategoryRequest(CategoryType.MEN_SINGLES, saved.getId()), currentUser.getId());
	verifyNoMoreInteractions(categoryService);
    }

    @Test
    void createWithMultipleCategories_savesAndReturnsMappedLite() {
        TournamentRequest request = new TournamentRequest(
                "Test Tournament",
            	true,
	    	Set.of(
			CategoryType.MEN_SINGLES,
			CategoryType.MEN_DOUBLES,
			CategoryType.MIXED_DOUBLES
		)
        );
        User currentUser = UserTestBuilder.aUser().build();

        Tournament saved = TournamentTestBuilder.aTournament().build();
        TournamentResponseLite lite = new TournamentResponseLite(
               10L,
               "Test Tournament",
                Stage.REGISTRATION,
                false,
                Instant.now()
        );

        when(userFinder.getUserOrThrow(currentUser.getId())).thenReturn(currentUser);
        when(tournamentMapper.toEntity(request)).thenReturn(saved);
        when(tournamentRepository.save(any(Tournament.class))).thenReturn(saved);
        when(tournamentMapper.toResponseLite(saved)).thenReturn(lite);

        assertThat(tournamentService.create(request, currentUser.getId())).isEqualTo(lite);
	verify(categoryService).create(new CategoryRequest(CategoryType.MEN_SINGLES, saved.getId()), currentUser.getId());
	verify(categoryService).create(new CategoryRequest(CategoryType.MEN_DOUBLES, saved.getId()), currentUser.getId());
	verify(categoryService).create(new CategoryRequest(CategoryType.MIXED_DOUBLES, saved.getId()), currentUser.getId());
	verifyNoMoreInteractions(categoryService);
    }


     @Test
     void updateTournamentName_whenHost_savesAndReturnsMappedLite() {
         Tournament tournament = TournamentTestBuilder.aTournament().build();

         TournamentNameUpdateRequest request = new TournamentNameUpdateRequest("New Tournament Name");

         Tournament updatedTournament = TournamentTestBuilder.aTournament().build();
         updatedTournament.setName("New Tournament Name");
         TournamentResponseLite lite = new TournamentResponseLite(
                 10L,
                 "New Tournament Name",
                 Stage.REGISTRATION,
                 false,
                 Instant.now()
         );

         when(tournamentFinder.getTournamentOrThrow(tournament.getId())).thenReturn(tournament);
         when(tournamentRepository.save(any(Tournament.class))).thenReturn(updatedTournament);
         when(tournamentMapper.toResponseLite(updatedTournament)).thenReturn(lite);

         TournamentResponseLite result = tournamentService.updateName(
                 tournament.getId(),
                 request,
                 tournament.getHost().getId()
         );
         assertThat(result).isEqualTo(lite);

         verify(tournamentMapper).updateNameEntity(request, tournament);
         verify(tournamentRepository).save(tournament);
         verify(tournamentMapper).toResponseLite(updatedTournament);
     }

     @Test
     void rejectsEmptyCategories() {
	     try (ValidatorFactory factory = Validation.buildDefaultValidatorFactory()) {
		     var violations = factory.getValidator()
			     .validate(new TournamentRequest("New Tournament Name", true, Set.of()));

		     assertEquals(1, violations.size());
		     assertEquals("At least one category must be selected", 
				     violations.iterator().next().getMessage());
	     }
     }

    @Test
    void codePrefix_cleansFirstWordOfName() {
        assertThat(TournamentService.codePrefix("Brooklyn Club 2025")).isEqualTo("brooklyn");
        assertThat(TournamentService.codePrefix("St.John's Open")).isEqualTo("stjohns");
        assertThat(TournamentService.codePrefix("  Café Open")).isEqualTo("cafe");
        assertThat(TournamentService.codePrefix("Wimbledonshire Cup")).isEqualTo("wimbledo");
        assertThat(TournamentService.codePrefix("!!! Open")).isEmpty();
        assertThat(TournamentService.codePrefix(null)).isEmpty();
    }

    @Test
    void generateCode_isLowercasePrefixPlusRandomPart() {
        assertThat(tournamentService.generateCode("Brooklyn Club")).matches("brooklyn_[a-z0-9]{12}");
        assertThat(tournamentService.generateCode("!!! Open")).matches("[a-z0-9]{12}");
    }

    @Test
    void regenerateCode_whenHost_replacesCode() {
        Tournament tournament = TournamentTestBuilder.aTournament().build();
        Long hostId = tournament.getHost().getId();
        String oldCode = tournament.getCode();

        when(tournamentFinder.getTournamentOrThrow(tournament.getId())).thenReturn(tournament);
        when(tournamentRepository.save(tournament)).thenReturn(tournament);

        TournamentCodeResponse response = tournamentService.regenerateCode(tournament.getId(), hostId);

        verify(tournamentFinder).assertHost(tournament, hostId);
        assertThat(response.code()).isNotEqualTo(oldCode).matches("test_[a-z0-9]{12}");
        assertThat(tournament.getCode()).isEqualTo(response.code());
    }

    @Test
    void regenerateCode_whenCodeAlreadyTaken_triesAgain() {
        Tournament tournament = TournamentTestBuilder.aTournament().build();
        Long hostId = tournament.getHost().getId();

        when(tournamentFinder.getTournamentOrThrow(tournament.getId())).thenReturn(tournament);
        when(tournamentRepository.existsByCode(any())).thenReturn(true, false);
        when(tournamentRepository.save(tournament)).thenReturn(tournament);

        tournamentService.regenerateCode(tournament.getId(), hostId);

        verify(tournamentRepository, times(2)).existsByCode(any());
    }

    @Test
    void regenerateCode_whenNotHost_throwsAndKeepsCode() {
        Tournament tournament = TournamentTestBuilder.aTournament().build();
        String oldCode = tournament.getCode();
        Long otherUserId = 3L;

        when(tournamentFinder.getTournamentOrThrow(tournament.getId())).thenReturn(tournament);
        doThrow(new ForbiddenException()).when(tournamentFinder).assertHost(tournament, otherUserId);

        assertThatThrownBy(() -> tournamentService.regenerateCode(tournament.getId(), otherUserId))
                .isInstanceOf(ForbiddenException.class);

        assertThat(tournament.getCode()).isEqualTo(oldCode);
        verify(tournamentRepository, never()).save(any());
    }
}
