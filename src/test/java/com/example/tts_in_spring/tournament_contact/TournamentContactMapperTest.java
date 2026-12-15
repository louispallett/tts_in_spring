package com.example.tts_in_spring.tournament_contact;

import com.example.tts_in_spring.tournament_contact.dto.*;
import com.example.tts_in_spring.tournament.TournamentTestBuilder;
import com.example.tts_in_spring.user.UserTestBuilder;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;
import static org.assertj.core.api.Assertions.assertThat;

public class TournamentContactMapperTest {
	private final TournamentContactMapper tournamentContactMapper = Mappers.getMapper(TournamentContactMapper.class);

	@Test
	void toResponse_mapsAllFields() {
		TournamentContactResponse response = tournamentContactMapper.toResponse(TournamentContactTestBuilder.aTournamentContact().build());

		assertThat(response.id()).isEqualTo(50L);
		assertThat(response.mobCode()).isEqualTo("+44");
		assertThat(response.mobile()).isEqualTo("1234567890");
		assertThat(response.user().id()).isEqualTo(1L);
	}

	@Test
	void toResponseLite_mapsAllFields() {
		TournamentContactResponseLite response = tournamentContactMapper.toResponseLite(TournamentContactTestBuilder.aTournamentContact().build());

		assertThat(response.mobCode()).isEqualTo("+44");
		assertThat(response.mobile()).isEqualTo("1234567890");
	}

	@Test
	void toEntity_mapsAllowedFieldsOnly() {
		TournamentContactRequest request = new TournamentContactRequest(
			TournamentTestBuilder.aTournament().build(),
			UserTestBuilder.aUser().build(),
			"+44",
			"1234567890"
		);

		TournamentContact tournamentContact = tournamentContactMapper.toEntity(request);

		assertThat(tournamentContact).isNotNull();

		assertThat(tournamentContact.getMobCode()).isEqualTo("+44");
		assertThat(tournamentContact.getMobile()).isEqualTo("1234567890");
		assertThat(tournamentContact.getUser()).isNotNull();
		assertThat(tournamentContact.getTournament()).isNotNull();
	}

	@Test
	void updateEntity_mapsFields() {
		TournamentContact tournamentContact = TournamentContactTestBuilder.aTournamentContact().build();

		TournamentContactUpdateRequest request = new TournamentContactUpdateRequest("+43", "0987654321");

		tournamentContactMapper.updateEntity(request, tournamentContact);

		assertThat(tournamentContact.getMobCode()).isEqualTo("+43");
		assertThat(tournamentContact.getMobile()).isEqualTo("0987654321");
		assertThat(tournamentContact.getId()).isEqualTo(50L);
	}
}
