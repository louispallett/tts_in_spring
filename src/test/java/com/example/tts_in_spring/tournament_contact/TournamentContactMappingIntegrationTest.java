package com.example.tts_in_spring.tournament_contact;

import com.example.tts_in_spring.tournament_contact.dto.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.junit.jupiter.SpringExtension;
import org.springframework.beans.factory.annotation.Autowired;

import static org.assertj.core.api.Assertions.assertThat;

@ExtendWith(SpringExtension.class)
@Import({TournamentContactMapperImpl.class})
public class TournamentContactMappingIntegrationTest {
	@Autowired
	private TournamentContactMapper tournamentContactMapper;

	@Test
	void toResponse_mapsAllScalarFields() {
		TournamentContactResponse response = tournamentContactMapper.toResponse(TournamentContactTestBuilder.aTournamentContact().build());

		assertThat(response.id()).isEqualTo(50L);
		assertThat(response.mobCode()).isEqualTo("+44");
		assertThat(response.mobile()).isEqualTo("1234567890");
	}
}
