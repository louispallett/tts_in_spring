package com.example.tts_in_spring.banner;

import com.example.tts_in_spring.exception.ForbiddenException;
import com.example.tts_in_spring.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class BannerFinder {
    private final BannerRepository bannerRepository;

    public Banner getBannerOrThrow(Long id) {
        return bannerRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Banner " + id + " not found"));
    }

    public void assertAuthorOrAdmin(Banner banner, Long userId) {
        if (
                !banner.getPost().getTournament().getHost().getId().equals(userId)
        ) {
            throw new ForbiddenException(
                    "Not author of " + banner.getPost().getTitle() + " (" + banner.getPost().getId() + ") or administrator"
            );
        }
    }
}
