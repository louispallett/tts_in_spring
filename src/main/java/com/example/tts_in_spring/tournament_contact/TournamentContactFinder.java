package com.example.tts_in_spring.tournament_contact;

import com.example.tts_in_spring.exception.ForbiddenException;
import com.example.tts_in_spring.exception.ResourceNotFoundException;
import com.example.tts_in_spring.player.Player;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
@RequiredArgsConstructor
public class TournamentContactFinder {
    private final TournamentContactRepository tournamentContactRepository;

    public TournamentContact getByIdOrThrow(Long id) {
        return tournamentContactRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Tournament Contact " + id + " not found"));
    }

    public Optional<TournamentContact> findByPlayer(Player player, Long tournamentId) {
        return tournamentContactRepository.findByPlayerDetails_User_IdAndPlayerDetails_Tournament_Id(player.getPlayerDetails().getUser().getId(), tournamentId);
    }

    public void assertOwner(TournamentContact tournamentContact, Long userId) {
        if (!tournamentContact.getPlayerDetails().getUser().getId().equals(userId)) {
            throw new ForbiddenException(
                    "Not player associated with contact"
            );
        }
    }
}
