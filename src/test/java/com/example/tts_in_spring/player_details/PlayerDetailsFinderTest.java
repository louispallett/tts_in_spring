package com.example.tts_in_spring.player_details;

import com.example.tts_in_spring.exception.ForbiddenException;
import com.example.tts_in_spring.exception.ResourceNotFoundException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
public class PlayerDetailsFinderTest {
    @Mock
    private PlayerDetailsRepository playerDetailsRepository;

    @InjectMocks
    private PlayerDetailsFinder playerDetailsFinder;

    @Test
    void getByIdOrThrow_whenPlayerDetailsExist_returnsThem() {
        PlayerDetails playerDetails = PlayerDetailsTestBuilder.aPlayerDetails().build();

        when(playerDetailsRepository.findById(playerDetails.getId())).thenReturn(Optional.of(playerDetails));

        assertThat(playerDetailsFinder.getByIdOrThrow(playerDetails.getId())).isSameAs(playerDetails);
    }

    @Test
    void getByIdOrThrow_whenPlayerDetailsDoNotExist_throws404() {
        when(playerDetailsRepository.findById(9999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> playerDetailsFinder.getByIdOrThrow(9999L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Player Details 9999 not found (PFE1)");
    }

    @Test
    void assertUser_whenUserOwnsPlayerDetails_doesNotThrow() {
        PlayerDetails playerDetails = PlayerDetailsTestBuilder.aPlayerDetails().build();

        assertThatCode(() -> playerDetailsFinder.assertUser(playerDetails, playerDetails.getUser().getId()))
                .doesNotThrowAnyException();
    }

    @Test
    void assertUser_whenUserDoesNotOwnPlayerDetails_throws403() {
        PlayerDetails playerDetails = PlayerDetailsTestBuilder.aPlayerDetails().build();

        assertThatThrownBy(() -> playerDetailsFinder.assertUser(playerDetails, 3L))
                .isInstanceOf(ForbiddenException.class);
    }
}
