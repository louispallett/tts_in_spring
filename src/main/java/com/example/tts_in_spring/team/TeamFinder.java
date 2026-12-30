package com.example.tts_in_spring.team;

import com.example.tts_in_spring.exception.ForbiddenException;
import com.example.tts_in_spring.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.List;

@Service
@RequiredArgsConstructor
public class TeamFinder {
    private final TeamRepository teamRepository;

    public Team getTeamOrThrow(Long id) {
        return teamRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Team " + id + " not found"));
    }

    // Every team the player has been in, including one they have since left
    public List<Team> getTeamsByPlayer(Long playerId) {
        return teamRepository.findByPlayers_IdOrderById(playerId);
    }

    public void assertHost(Team team, Long userId) {
        if (!team.getCategory().getTournament().getHost().getId().equals(userId)) {
            throw new ForbiddenException(
                    "Not host of tournament "
                            + team.getCategory().getTournament().getName()
                            + " ("
                            + team.getCategory().getTournament().getId()
                            + ")"
            );
        }
    }
}
