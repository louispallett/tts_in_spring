package com.example.tts_in_spring.category;

import com.example.tts_in_spring.category.dto.CategoryLockedUpdateRequest;
import com.example.tts_in_spring.category.dto.CategoryRequest;
import com.example.tts_in_spring.category.dto.CategoryResponse;
import com.example.tts_in_spring.category.dto.CategoryResponseLite;
import com.example.tts_in_spring.exception.ConflictException;
import com.example.tts_in_spring.exception.ForbiddenException;
import com.example.tts_in_spring.tournament.Tournament;
import com.example.tts_in_spring.tournament.TournamentFinder;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class CategoryService {
    private final CategoryRepository categoryRepository;
    private final CategoryMapper categoryMapper;
    private final TournamentFinder tournamentFinder;
    private final CategoryFinder categoryFinder;


    @Transactional(readOnly = true)
    public List<CategoryResponse> getAll() {
        return categoryRepository.findAll()
                .stream()
                .map(categoryMapper::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public CategoryResponse getById(Long id, Long userId) {
        Category category = categoryFinder.getCategoryOrThrow(id);

        if (userId.equals(category.getTournament().getHost().getId())) return categoryMapper.toResponse(category);

        if (categoryFinder.isAuthorized(category, userId)) {
            return categoryMapper.toResponse(category);
        }

        throw new ForbiddenException();
    }

    @Transactional
    public CategoryResponseLite create(CategoryRequest categoryRequest, Long userId) {
        Tournament tournament = tournamentFinder.getTournamentOrThrow(categoryRequest.tournamentId());
        tournamentFinder.assertHost(tournament, userId);

        Optional<Category> categoryExists = categoryRepository.findCategoryByTournamentIdAndName(tournament.getId(), categoryRequest.name());

        if (categoryExists.isPresent())
            throw new ConflictException("Category of this type already exists in " + tournament.getName());

        Category category = categoryMapper.toEntity(categoryRequest);
        category.setTournament(tournament);

        category.setDoubles(!Objects.equals(categoryRequest.name(), Type.MEN_SINGLES)
                && !Objects.equals(categoryRequest.name(), Type.WOMEN_SINGLES));

        Category savedCategory = categoryRepository.save(category);
        return categoryMapper.toResponseLite(savedCategory);
    }

    @Transactional
    public CategoryResponseLite updateLocked(Long id, CategoryLockedUpdateRequest request, Long userId) {
        Category category = categoryFinder.getCategoryOrThrow(id);
        categoryFinder.assertHost(category, userId);

        categoryMapper.updateLockedEntity(request, category);

        Category savedCategory = categoryRepository.save(category);
        return categoryMapper.toResponseLite(savedCategory);
    }

    @Transactional
    public void delete(Long id, Long userId) {
        Category category = categoryFinder.getCategoryOrThrow(id);
        categoryFinder.assertHost(category, userId);

	if (categoryRepository.countByTournamentId(category.getTournament().getId()) <= 1) {
		throw new ConflictException("A tournament must have at least one category");
	}

        categoryRepository.delete(category);
    }
}
