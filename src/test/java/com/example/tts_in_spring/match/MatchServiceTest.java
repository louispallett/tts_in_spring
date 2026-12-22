package com.example.tts_in_spring.match;

import com.example.tts_in_spring.category.CategoryType;
import com.example.tts_in_spring.category.Eligibility;
import com.example.tts_in_spring.category.dto.CategoryResponseLite;
import com.example.tts_in_spring.exception.ForbiddenException;
import com.example.tts_in_spring.match.dto.*;
import com.example.tts_in_spring.participant.Participant;
import com.example.tts_in_spring.participant.ParticipantTestBuilder;
import com.example.tts_in_spring.player.Player;
import com.example.tts_in_spring.player.PlayerTestBuilder;
import com.example.tts_in_spring.score.dto.ScoreResponse;
import com.example.tts_in_spring.user.dto.UserResponseLite;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.AssertionsForClassTypes.assertThatThrownBy;
import static org.mockito.Mockito.*;
import static org.assertj.core.api.Assertions.assertThat;

@ExtendWith(MockitoExtension.class)
public class MatchServiceTest {
    @Mock
    private MatchRepository matchRepository;

    @Mock
    private MatchMapper matchMapper;

    @Mock
    private MatchFinder matchFinder;

    @InjectMocks
    private MatchService matchService;

    private MatchResponse buildMatchResponse() {
        return new MatchResponse(
                100000L,
                "",
                State.SCHEDULED,
                Instant.now(),
                false,
                new CategoryResponseLite(100L, CategoryType.MEN_SINGLES, "Mens Singles", Eligibility.MALE, false),
                null,
                new ScoreResponse(10L, Instant.now(), new UserResponseLite(1L, "John", "Doe")),
                List.of(),
                List.of()
        );
    }

    private MatchResponseLite buildMatchResponseLite() {
        return new MatchResponseLite(
                100000L,
                "",
                State.SCHEDULED,
                Instant.MIN,
                false
        );
    }

    @Test
    void getAll_returnsMappedResponse() {
        Match match = MatchTestBuilder.aMatch().build();
        MatchResponse response = buildMatchResponse();

        when(matchRepository.findAll()).thenReturn(List.of(match));
        when(matchMapper.toResponse(match)).thenReturn(response);

        List<MatchResponse> result = matchService.getAll();

        assertThat(result).containsExactly(response);
    }

    @Test
    void getAll_whenEmpty_returnsEmptyList() {
        when(matchRepository.findAll()).thenReturn(List.of());

        assertThat(matchService.getAll()).isEmpty();
    }

    @Test 
    void getById_whenHost_returnsMappedResponse() {
        Match match = MatchTestBuilder.aMatch().build();
        MatchResponse response = buildMatchResponse();
        Long hostId = match.getCategory().getTournament().getHost().getId();

        when(matchFinder.getMatchOrThrow(match.getId())).thenReturn(match);
        when(matchFinder.isHost(match, hostId)).thenReturn(true);
        when(matchMapper.toResponse(match)).thenReturn(response);

        assertThat(matchService.getById(match.getId(), hostId)).isEqualTo(response);
    }


    @Test
    void getById_whenParticipant_returnsMappedResponse() {
        Match match = MatchTestBuilder.aMatch().build();
        MatchResponse response = buildMatchResponse();
        Player player = PlayerTestBuilder.aPlayer().build();
        Participant participant = ParticipantTestBuilder.aParticipant().withPlayer(player).build();
        match.getParticipants().add(participant);

        when(matchFinder.getMatchOrThrow(match.getId())).thenReturn(match);
        when(matchFinder.isParticipant(match, player.getPlayerDetails().getUser().getId())).thenReturn(true);
        when(matchMapper.toResponse(match)).thenReturn(response);

        assertThat(matchService.getById(match.getId(), player.getPlayerDetails().getUser().getId())).isEqualTo(response);
    }

    @Test
    void getById_whenNotAuthorized_returns403() {
        Match match = MatchTestBuilder.aMatch().build();

        when(matchFinder.getMatchOrThrow(match.getId())).thenReturn(match);

        assertThatThrownBy(() -> matchService.getById(match.getId(), 3L))
                .isInstanceOf(ForbiddenException.class);
    }

    @Test
    void updateDeadline_whenHost_savesAndReturnsMappedLite() {
        Match match = MatchTestBuilder.aMatch().build();

        MatchUpdateDeadlineRequest request = new MatchUpdateDeadlineRequest(Instant.MIN);

        MatchResponseLite lite = buildMatchResponseLite();

        when(matchFinder.getMatchOrThrow(match.getId())).thenReturn(match);
        when(matchMapper.toResponseLite(match)).thenReturn(lite);

        assertThat(matchService.updateDeadline(
                match.getId(),
                request,
                match.getCategory().getTournament().getHost().getId())
        ).isEqualTo(lite);

        verify(matchMapper).updateDeadlineEntity(request, match);
        verify(matchMapper).toResponseLite(match);
    }

    @Test
    void deleteMatch_whenHost_deletesMatch() {
        Match match = MatchTestBuilder.aMatch().build();

        when(matchFinder.getMatchOrThrow(match.getId())).thenReturn(match);

        matchService.delete(match.getId(), match.getCategory().getTournament().getHost().getId());

        verify(matchRepository).delete(match);
    }
}
