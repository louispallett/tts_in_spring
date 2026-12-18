package com.example.tts_in_spring.tournament;

import com.example.tts_in_spring.exception.IllegalStageException;
import com.example.tts_in_spring.exception.ResourceNotFoundException;
import com.example.tts_in_spring.exception.ForbiddenException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Locale;

@Service
@RequiredArgsConstructor
public class TournamentFinder {
    private final TournamentRepository tournamentRepository;

    public Tournament getTournamentOrThrow(Long id) {
        return tournamentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Tournament " + id + " not found"));
    }

    public Tournament getTournamentByCodeOrThrow(String code) {
        String normalised = code == null ? "" : code.trim().toLowerCase(Locale.ROOT);
        return tournamentRepository.findByCode(normalised)
                .orElseThrow(() -> new ResourceNotFoundException("Invalid Tournament Code"));
    }

    public void assertHost(Tournament tournament, Long userId) {
        if (!tournament.getHost().getId().equals(userId)) {
            throw new ForbiddenException(
                    "Not host of tournament "
                            + tournament.getName()
                            + " ("
                            + tournament.getId()
                            + ")"
            );
        }
    }

    public void assertStage(Stage stage, Stage expectedStage) {
        if (!stage.equals(expectedStage))
            throw new IllegalStageException("You cannot make this request at this time. Invalid stage (A_STG1)");
    }

    public void assertStageIn(Stage stage, Stage... allowedStages) {
        for (Stage allowed : allowedStages) {
            if (stage.equals(allowed)) return;
        }
        throw new IllegalStageException("You cannot make this request at this time. Invalid stage (A_STG2)");
    }
}