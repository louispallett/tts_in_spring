package com.example.tts_in_spring.user;

import com.example.tts_in_spring.category.CategoryLiteMapperImpl;
import com.example.tts_in_spring.category.CategoryMapperImpl;
import com.example.tts_in_spring.match.MatchMapperImpl;
import com.example.tts_in_spring.participant.ParticipantMapperImpl;
import com.example.tts_in_spring.player.PlayerMapperImpl;
import com.example.tts_in_spring.team.TeamMapperImpl;
import com.example.tts_in_spring.tournament.TournamentMapperImpl;
import com.example.tts_in_spring.user.dto.UserResponse;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.junit.jupiter.SpringExtension;

import static org.assertj.core.api.Assertions.assertThat;

@ExtendWith(SpringExtension.class)
@Import({
        UserMapperImpl.class,
        TournamentMapperImpl.class,
        CategoryMapperImpl.class,
        PlayerMapperImpl.class,
        TeamMapperImpl.class,
        MatchMapperImpl.class,
        ParticipantMapperImpl.class,
        CategoryLiteMapperImpl.class
})
class UserMappingIntegrationTest {
    @Autowired
    private UserMapper userMapper;

    @Test
    void toResponse_mapsAllScalarFields() {
        UserResponse response = userMapper.toResponse(UserTestBuilder.aUser().build());

        assertThat(response.id()).isEqualTo(1L);
        assertThat(response.firstName()).isEqualTo("John");
        assertThat(response.lastName()).isEqualTo("Doe");
        assertThat(response.email()).isEqualTo("john.doe@example.com");
    }
}
