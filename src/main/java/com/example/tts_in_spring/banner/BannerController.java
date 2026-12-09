package com.example.tts_in_spring.banner;

import com.example.tts_in_spring.banner.dto.BannerRequest;
import com.example.tts_in_spring.banner.dto.BannerResponse;
import com.example.tts_in_spring.banner.dto.BannerResponseLite;
import com.example.tts_in_spring.banner.dto.BannerUpdateRequest;
import com.example.tts_in_spring.security.UserPrincipal;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/banner")
public class BannerController {
    private final BannerService bannerService;

    @GetMapping("/{id}")
    public ResponseEntity<BannerResponse> getById(
            @PathVariable Long id
    ) {
        return ResponseEntity.ok(bannerService.getById(id));
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<BannerResponseLite> create(
            @Valid @RequestPart("data") BannerRequest request,
            @RequestPart("file") MultipartFile file,
            @AuthenticationPrincipal UserPrincipal user
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(bannerService.create(request, file, user.userId()));
    }

    @PutMapping(value = "/{id}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<BannerResponseLite> update(
            @PathVariable Long id,
            @Valid @RequestPart("data") BannerUpdateRequest request,
            @RequestPart("file") MultipartFile file,
            @AuthenticationPrincipal UserPrincipal user
    ) {
        return ResponseEntity.ok(bannerService.update(id, request, user.userId(), file));
    }

    @PutMapping("/{id}/no-file")
    public ResponseEntity<BannerResponseLite> updateNoFile(
            @PathVariable Long id,
            @Valid @RequestPart("data") BannerUpdateRequest request,
            @AuthenticationPrincipal UserPrincipal user
    ) {
        return ResponseEntity.ok(bannerService.update(id, request, user.userId()));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(
            @PathVariable Long id,
            @AuthenticationPrincipal UserPrincipal user
    ) {
        bannerService.delete(id, user.userId());
        return ResponseEntity.noContent().build();
    }
}
