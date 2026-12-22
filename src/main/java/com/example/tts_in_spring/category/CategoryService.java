package com.example.tts_in_spring.category;

import com.example.tts_in_spring.category.dto.CategoryHostResponse;
import com.example.tts_in_spring.category.dto.CategoryRequest;
import com.example.tts_in_spring.category.dto.CategoryResponse;
import com.example.tts_in_spring.category.dto.CategoryResponseLite;
import com.example.tts_in_spring.exception.ConflictException;
import com.example.tts_in_spring.exception.ForbiddenException;
import com.example.tts_in_spring.tournament.Tournament;
import com.example.tts_in_spring.tournament.Stage;
import com.example.tts_in_spring.tournament.TournamentFinder;
import com.example.tts_in_spring.player.PlayerFinder;
import com.example.tts_in_spring.player_details.PlayerDetailsService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class CategoryService {
    private final CategoryRepository categoryRepository;
    private final CategoryMapper categoryMapper;
    private final TournamentFinder tournamentFinder;
    private final CategoryFinder categoryFinder;
    private final PlayerFinder playerFinder;
    private final PlayerDetailsService playerDetailsService;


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

        if (categoryFinder.canView(category, userId)) {
            return categoryMapper.toResponse(category);
        }

        throw new ForbiddenException();
    }

    @Transactional(readOnly = true)
    public CategoryHostResponse getByIdForHost(Long id, Long userId) {
        Category category = categoryFinder.getCategoryOrThrow(id);
        categoryFinder.assertHost(category, userId);

        return categoryMapper.toHostResponse(category);
    }

    @Transactional
    public CategoryResponseLite create(CategoryRequest request, Long userId) {
        Tournament tournament = tournamentFinder.getTournamentOrThrow(request.tournamentId());
        tournamentFinder.assertHost(tournament, userId);

	    tournamentFinder.assertStageIn(tournament.getStage(), Stage.REGISTRATION, Stage.REGISTRATION_CLOSED);

        if (categoryFinder.existsByTournamentIdAndName(request.tournamentId(), request.categoryType()))
            throw new ConflictException("Category of this type already exists in " + tournament.getName());

        Category category = categoryMapper.toEntity(request);
        category.setTournament(tournament);

        Category savedCategory = categoryRepository.save(category);
        return categoryMapper.toResponseLite(savedCategory);
    }

    @Transactional
    public void delete(Long id, Long userId) {
        Category category = categoryFinder.getCategoryOrThrow(id);
        categoryFinder.assertHost(category, userId);

	    tournamentFinder.assertStageIn(category.getTournament().getStage(), Stage.REGISTRATION, Stage.REGISTRATION_CLOSED);

	    if (categoryRepository.countByTournamentId(category.getTournament().getId()) <= 1) {
	    	throw new ConflictException("A tournament must have at least one category");
	    }

        Long tournamentId = category.getTournament().getId();

        // A user whose only player entry in this tournament is in this category leaves the tournament along with it,
        // so their contact details and PlayerDetails for it go too.
        List<Long> leavingUserIds = category.getPlayers().stream()
                .map(player -> player.getPlayerDetails().getUser().getId())
                .filter(playerUserId -> !playerFinder.isPlayerInOtherCategory(playerUserId, tournamentId, category.getId()))
                .toList();

        categoryRepository.delete(category);

        playerDetailsService.deleteAllByTournamentAndUsers(tournamentId, leavingUserIds);
    }
}
