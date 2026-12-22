package com.example.tts_in_spring.player_details;

import com.example.tts_in_spring.player_details.dto.PlayerDetailsHostResponse;
import com.example.tts_in_spring.player_details.dto.PlayerDetailsResponse;
import com.example.tts_in_spring.player_details.dto.PlayerDetailsUpdateRankRequest;
import com.example.tts_in_spring.player_details.dto.PlayerDetailsUpdateSeededRequest;
import com.example.tts_in_spring.security.UserPrincipal;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/player_details")
public class PlayerDetailsController {
    private final PlayerDetailsService playerDetailsService;

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<PlayerDetailsResponse>> getAll() {
        return ResponseEntity.ok(playerDetailsService.getAll());
    }

    @PatchMapping("/{id}/update-rank")
    public ResponseEntity<PlayerDetailsHostResponse> updateRank(
            @PathVariable Long id,
            @Valid @RequestBody PlayerDetailsUpdateRankRequest request,
            @AuthenticationPrincipal UserPrincipal user
    ) {
        return ResponseEntity.ok(playerDetailsService.updateRank(id, request, user.userId()));
    }

    @PatchMapping("/{id}/update-seeded")
    public ResponseEntity<PlayerDetailsHostResponse> updateSeeded(
            @PathVariable Long id,
            @Valid @RequestBody PlayerDetailsUpdateSeededRequest request,
            @AuthenticationPrincipal UserPrincipal user
    ) {
        return ResponseEntity.ok(playerDetailsService.updateSeeded(id, request, user.userId()));
    }
}
