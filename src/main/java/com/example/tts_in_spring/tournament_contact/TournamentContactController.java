package com.example.tts_in_spring.tournament_contact;

import com.example.tts_in_spring.security.UserPrincipal;
import com.example.tts_in_spring.tournament_contact.dto.TournamentContactResponse;
import com.example.tts_in_spring.tournament_contact.dto.TournamentContactResponseLite;
import com.example.tts_in_spring.tournament_contact.dto.TournamentContactUpdateRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/tournament_contact")
public class TournamentContactController {
    private final TournamentContactService tournamentContactService;

    @GetMapping("/match/{matchId}")
    public ResponseEntity<List<TournamentContactResponse>> getByMatch(
            @PathVariable Long matchId,
            @AuthenticationPrincipal UserPrincipal user
    ) {
        return ResponseEntity.ok(tournamentContactService.getByMatch(matchId, user.userId()));
    }

    @PutMapping("/{id}")
    public ResponseEntity<TournamentContactResponseLite> update(
            @PathVariable Long id,
            @Valid @RequestBody TournamentContactUpdateRequest request,
            @AuthenticationPrincipal UserPrincipal user
    ) {
        return ResponseEntity.ok(tournamentContactService.update(id, request, user.userId()));
    }
}
