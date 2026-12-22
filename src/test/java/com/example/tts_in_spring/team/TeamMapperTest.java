package com.example.tts_in_spring.team;

import com.example.tts_in_spring.category.Eligibility;
import com.example.tts_in_spring.category.CategoryLiteMapper;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.test.util.ReflectionTestUtils;
import com.example.tts_in_spring.participant.ParticipantMapper;
import com.example.tts_in_spring.player.PlayerMapper;
import com.example.tts_in_spring.team.dto.TeamResponse;
import com.example.tts_in_spring.team.dto.TeamResponseLite;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import static org.assertj.core.api.Assertions.assertThat;

public class TeamMapperTest {
    @MockitoBean
    private PlayerMapper playerMapper;

    @MockitoBean
    private ParticipantMapper participantMapper;

    private final TeamMapper teamMapper = Mappers.getMapper(TeamMapper.class);

    // Mappers.getMapper doesn't inject the mappers this one uses, so the category mapping is wired in by hand.
    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(teamMapper, "categoryLiteMapper", Mappers.getMapper(CategoryLiteMapper.class));
    }

    @Test
    void toResponse_mapsAllFields() {
        TeamResponse response = teamMapper.toResponse(TeamTestBuilder.aTeam().build());

        assertThat(response.id()).isEqualTo(10000L);
        assertThat(response.category()).isNotNull();
        assertThat(response.category().name()).isEqualTo("Men's Singles");
        assertThat(response.category().eligibility()).isEqualTo(Eligibility.MALE);
    }

    @Test
    void toResponseLite_mapsAllFields() {
        TeamResponseLite response = teamMapper.toResponseLite(TeamTestBuilder.aTeam().build());

        assertThat(response.id()).isEqualTo(10000L);
    }
}
