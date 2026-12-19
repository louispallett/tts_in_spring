package com.example.tts_in_spring.player;

import com.example.tts_in_spring.category.Category;
import com.example.tts_in_spring.category.CategoryFinder;
import com.example.tts_in_spring.category.CategoryType;
import com.example.tts_in_spring.emailer.EmailerService;
import com.example.tts_in_spring.emailer.dto.EmailRequest;
import com.example.tts_in_spring.emailer.dto.GenericHostEmail;
import com.example.tts_in_spring.exception.ConflictException;
import com.example.tts_in_spring.exception.GenericBadRequestException;
import com.example.tts_in_spring.exception.ForbiddenException;
import com.example.tts_in_spring.notification.NotificationService;
import com.example.tts_in_spring.observer.ObserverFinder;
import com.example.tts_in_spring.player.dto.*;
import com.example.tts_in_spring.tournament.Stage;
import com.example.tts_in_spring.tournament.Tournament;
import com.example.tts_in_spring.tournament.TournamentFinder;
import com.example.tts_in_spring.tournament_contact.TournamentContactService;
import com.example.tts_in_spring.tournament_contact.dto.TournamentContactRequest;
import com.example.tts_in_spring.user.User;
import com.example.tts_in_spring.user.UserFinder;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.EnumSet;

@Service
@RequiredArgsConstructor
public class PlayerService {
    private final PlayerRepository playerRepository;
    private final PlayerMapper playerMapper;
    private final CategoryFinder categoryFinder;
    private final UserFinder userFinder;
    private final PlayerFinder playerFinder;
    private final ObserverFinder observerFinder;
    private final NotificationService notificationService;
    private final TournamentFinder tournamentFinder;
    private final EmailerService emailerService;
    private final TournamentContactService tournamentContactService;


    @Transactional(readOnly = true)
    public List<PlayerResponse> getAll() {
        return playerRepository.findAll()
                .stream()
                .map(playerMapper::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public PlayerResponse getById(Long id, Long userId) {
        Player player = playerFinder.getPlayerOrThrow(id);

        if (
                player.getUser().getId().equals(userId) ||
                        player.getCategory().getTournament().getHost().getId().equals(userId)
        ) {
            return playerMapper.toResponse(player);
        }

        throw new ForbiddenException();
    }

    @Transactional
    public Player create(@Valid PlayerRequest request, Long tournamentId, Long userId) {
        User user = userFinder.getUserOrThrow(userId);
        Category category = categoryFinder.getCategoryByTournamentIdAndNameOrThrow(tournamentId, request.name());

	if (!category.getCategoryType().accepts(request.male())) {
		throw new GenericBadRequestException(
			"You cannot join " + category.getCategoryType().getDisplayName()
		);
	}

	Optional<Player> playerExists = playerFinder.getByUserIdAndCategoryId(userId, category.getId());

        if (playerExists.isPresent())
            throw new ConflictException(
                    "User " + user.getFirstName()
                            + " " + user.getLastName() + " is already part of category "
                            + category.getCategoryType() + " (" + category.getId() + ")"
            );

        Player player = playerMapper.toEntity(request);
        player.setUser(user);
        player.setCategory(category);
        player.setRank(0);
        player.setSeeded(false);

        return playerRepository.save(player);
    }

    @Transactional
    public List<Player> joinTournament(JoinTournamentRequest request, Long userId) {
        List<Player> players = new ArrayList<>();

	for (CategoryType categoryType : EnumSet.copyOf(request.categories())) {
		players.add(create(new PlayerRequest(request.male(), categoryType), request.tournamentId(), userId));
	}

        return players;
    }

    @Transactional
    public List<PlayerResponse> joinTournamentParent(JoinTournamentRequestParent request, Long userId) {
        Tournament tournament = tournamentFinder.getTournamentByCodeOrThrow(request.tournamentCode());
        if (!tournament.getStage().equals(Stage.REGISTRATION))
            throw new ForbiddenException("Registration for " + tournament.getName() + " has now closed");

        if (observerFinder.isObserver(userId, tournament.getId())) {
            throw new ConflictException("You are already an observer in this tournament");
        }

	// If user has already signed up and is now joining more categories, this makes sure that they are not joining 
	// incompatible categories - i.e. originally joined MEN_SINGLES and now attempt to join WOMEN_DOUBLES
	if (playerFinder.hasDifferentGenderInTournament(userId, tournament.getId(), request.male())) {
		throw new ConflictException("Gender must match your other categories in this tournament");
	}

        if(tournament.isShowMobile()) {
            tournamentContactService.create(new TournamentContactRequest(
                tournament,
                userFinder.getUserOrThrow(userId),
                request.mobCode().trim(),
                request.mobile().trim()
            ));
        }

        List<Player> players = joinTournament(new JoinTournamentRequest(
                request.tournamentCode().trim(),
                request.male(),
		tournament.getId(),
                request.categories()),
                userId
        );

        notificationService.handleJoinTournamentNotification(players);

        return players.stream().map(playerMapper::toResponse).toList();
    }

    public void email(
            Long id,
            EmailRequest request,
            Long userId
    ) {
        Player player = playerFinder.getPlayerOrThrow(id);
        playerFinder.assertHost(player, userId);
        User user = player.getUser();
        Tournament tournament = player.getCategory().getTournament();

        emailerService.sendGenericHostEmail(new GenericHostEmail(
                user.getFirstName(),
                tournament.getName(),
                user.getEmail(),
                tournament.getHost().getFullName()
        ), request);
    }

    @Transactional
    public PlayerHostResponseLite updateRank(Long id, PlayerUpdateRankRequest request, Long userId) {
        Player player = playerFinder.getPlayerOrThrow(id);
        playerFinder.assertHost(player, userId);

        playerMapper.updateRankEntity(request, player);

        Player savedPlayer = playerRepository.save(player);
        return playerMapper.toHostResponseLite(savedPlayer);
    }

    @Transactional
    public PlayerHostResponseLite updateSeeded(Long id, PlayerUpdateSeededRequest request, Long userId) {
        Player player = playerFinder.getPlayerOrThrow(id);
        playerFinder.assertHost(player, userId);

        playerMapper.updateSeededEntity(request, player);

        Player savedPlayer = playerRepository.save(player);
        return playerMapper.toHostResponseLite(savedPlayer);
    }

    @Transactional
    public void addTeam(Long id, AddTeamRequest request) {
        Player player = playerFinder.getPlayerOrThrow(id);

        playerMapper.updateTeamEntity(request, player);
    }

    @Transactional
    public void delete(Long id, Long userId) {
        Player player = playerFinder.getPlayerOrThrow(id);
        playerFinder.assertHost(player, userId);

        tournamentFinder.assertStage(player.getCategory().getTournament().getStage(), Stage.REGISTRATION_CLOSED);

        Long tournamentId = player.getCategory().getTournament().getId();
        Long playerUserId = player.getUser().getId();

        // If this is the user's only player entry in the tournament, removing it removes them from the tournament,
        // so their contact details for it go too.
        boolean leavingTournament = !playerFinder.isPlayerInOtherCategory(playerUserId, tournamentId, player.getCategory().getId());

        playerRepository.delete(player);

        if (leavingTournament) {
            tournamentContactService.deleteAllByTournamentAndUsers(tournamentId, List.of(playerUserId));
        }
    }
}
