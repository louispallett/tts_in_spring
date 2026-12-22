package com.example.tts_in_spring.player_details;

import com.example.tts_in_spring.exception.ForbiddenException;
import com.example.tts_in_spring.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class PlayerDetailsFinder {
    private final PlayerDetailsRepository playerDetailsRepository;

    public PlayerDetails getByIdOrThrow(Long id) {
        return playerDetailsRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Player Details " + id + " not found (PFE1)"));
    }

    public void assertUser(PlayerDetails playerDetails, Long userId) {
        if (!playerDetails.getUser().getId().equals(userId)) {
            throw new ForbiddenException(
                    "Not player associated with information (PFE2)"
            );
        }
    }
}
