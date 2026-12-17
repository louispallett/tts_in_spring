package com.example.tts_in_spring.category;

import com.example.tts_in_spring.exception.ResourceNotFoundException;
import com.example.tts_in_spring.exception.ForbiddenException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
@RequiredArgsConstructor
public class CategoryFinder {
    private final CategoryRepository categoryRepository;

    public Category getCategoryOrThrow(Long id) {
        return categoryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Category " + id + " not found"));
    }

    public Optional<Category> getCategoryByTournamentIdAndName(Long tournamentId, Type name) {
	return categoryRepository.findByTournamentIdAndName(tournamentId, name);
    }

    public Category getCategoryByTournamentIdAndNameOrThrow(Long tournamentId, Type name) {
	return categoryRepository.findByTournamentIdAndName(tournamentId, name)
                .orElseThrow(() -> new ResourceNotFoundException("Category " + name + " not found"));
    }

    public boolean existsByTournamentIdAndName(Long tournamentId, Type name) {
	    return categoryRepository.existsByTournamentIdAndName(tournamentId, name);
    }

    public void assertHost(Category category, Long userId) {
        if (!category.getTournament().getHost().getId().equals(userId)) {
            throw new ForbiddenException(
                    "Not host of tournament "
                            + category.getTournament().getName()
                            + " ("
                            + category.getTournament().getId()
                            + ")"
            );
        }
    }

    private boolean isHost(Category category, Long userId) {
        return category.getTournament().getHost().getId().equals(userId);
    }

    private boolean isPlayer(Category category, Long userId) {
        return category.getPlayers().stream()
                .anyMatch(player -> player.getUser().getId().equals(userId));
    }

    private boolean isObserver(Category category, Long userId) {
        return category.getTournament().getObservers().stream()
                .anyMatch(observer -> (
                        observer.getUser().getId().equals(userId)
                                && observer.getTournament().equals(category.getTournament())
                ));
    }

    public boolean canView(Category category, Long userId) {
        return isHost(category, userId) || isPlayer(category, userId) || isObserver(category, userId);
    }
}
