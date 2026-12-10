package com.example.tts_in_spring.tournament_contact;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
public class TournamentContactFinderTest {
    @Mock
    private TournamentContactRepository tournamentContactRepository;

    @InjectMocks
    private TournamentContactFinder tournamentContactFinder;

    @Test
    void getTournamentContactOrThrow_whenTournamentContactExists_returnsTournamentContact() {
        TournamentContact tournamentContact = TournamentContactTestBuilder.aTournamentContact().build();

        when(tournamentContactRepository.findById(tournamentContact.getId())).thenReturn(Optional.of(tournamentContact));

        assertThat(tournamentContactFinder.getByIdOrThrow(tournamentContact.getId())).isEqualTo(tournamentContact);
    }


}
