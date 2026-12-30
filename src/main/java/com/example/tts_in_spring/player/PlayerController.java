package com.example.tts_in_spring.player;

import com.example.tts_in_spring.emailer.dto.EmailRequest;
import com.example.tts_in_spring.player.dto.*;
import com.example.tts_in_spring.security.UserPrincipal;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/player")
public class PlayerController {
    private final PlayerService playerService;
    private final PlayerReserveService playerReserveService;

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<PlayerResponse>> getAll() {
        return ResponseEntity.ok(playerService.getAll());
    }

    @GetMapping("/{id}")
    public ResponseEntity<PlayerResponse> getPlayer(
            @PathVariable Long id,
            @AuthenticationPrincipal UserPrincipal user
    ) {
        return ResponseEntity.ok(playerService.getById(id, user.userId()));
    }

    @GetMapping("/{tournamentId}/me")
    public ResponseEntity<List<PlayerCategoryResponse>> getUserPlayersByTournament(
            @PathVariable Long tournamentId,
            @AuthenticationPrincipal UserPrincipal user
    ) {
        return ResponseEntity.ok(playerService.getUserPlayersByTournament(tournamentId, user.userId()));
    }

    @PostMapping("/join-tournament")
    public ResponseEntity<?> joinTournament(
            @Valid @RequestBody JoinTournamentRequestParent request,
            @AuthenticationPrincipal UserPrincipal user
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(playerService.joinTournamentParent(request, user.userId()));
    }

    @PostMapping("/email")
    public ResponseEntity<Void> email(
            @PathVariable Long id,
            @Valid @RequestBody EmailRequest request,
            @AuthenticationPrincipal UserPrincipal user
    ) {
        playerService.email(id, request, user.userId());
        return ResponseEntity.accepted().build();
    }

    @PatchMapping("/{id}/update-status")
    public ResponseEntity<PlayerHostResponse> updateStatus(
            @PathVariable Long id,
            @Valid @RequestBody PlayerUpdateStatusRequest request,
            @AuthenticationPrincipal UserPrincipal user
    ) {
        return ResponseEntity.ok(playerReserveService.updateStatus(id, request, user.userId()));
    }

    @PostMapping("/{id}/substitute")
    public ResponseEntity<PlayerHostResponse> substitute(
            @PathVariable Long id,
            @Valid @RequestBody PlayerSubstituteRequest request,
            @AuthenticationPrincipal UserPrincipal user
    ) {
        return ResponseEntity.ok(playerReserveService.substitute(id, request, user.userId()));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(
            @PathVariable Long id,
            @AuthenticationPrincipal UserPrincipal user
    ) {
        playerService.delete(id, user.userId());
        return ResponseEntity.noContent().build();
    }
}
