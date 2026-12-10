package com.example.tts_in_spring.player;

import com.example.tts_in_spring.category.Category;
import com.example.tts_in_spring.category.CategoryFinder;
import com.example.tts_in_spring.emailer.EmailerService;
import com.example.tts_in_spring.emailer.dto.EmailRequest;
import com.example.tts_in_spring.emailer.dto.GenericHostEmail;
import com.example.tts_in_spring.exception.ConflictException;
import com.example.tts_in_spring.exception.ForbiddenException;
import com.example.tts_in_spring.exception.GenericBadRequestException;
import com.example.tts_in_spring.notification.NotificationService;
import com.example.tts_in_spring.observer.ObserverFinder;
import com.example.tts_in_spring.player.dto.*;
import com.example.tts_in_spring.tournament.Stage;
import com.example.tts_in_spring.tournament.Tournament;
import com.example.tts_in_spring.tournament.TournamentFinder;
import com.example.tts_in_spring.tournament_contact.TournamentContact;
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
    public List<PlayerResponse> getAllPlayers() {
        return playerRepository.findAll()
                .stream()
                .map(playerMapper::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public PlayerResponse getPlayerById(Long id, Long userId) {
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
    public Player createPlayer(PlayerRequest playerRequest, Long userId) {
        User user = userFinder.getUserOrThrow(userId);
        Category category = categoryFinder.getCategoryOrThrow(playerRequest.categoryId());

        if (!category.getPlayers().stream().filter(p -> p.getUser().getId().equals(userId)).toList().isEmpty())
            throw new ConflictException(
                    "User " + user.getFirstName()
                            + " " + user.getLastName() + " is already part of category "
                            + category.getName() + " (" + category.getId() + ")"
            );

        Player player = playerMapper.toEntity(playerRequest);
        player.setUser(user);
        player.setCategory(category);
        player.setRank(0);
        player.setSeeded(false);

        return playerRepository.save(player);
    }

    @Transactional
    public List<Player> joinTournament(@Valid JoinTournamentRequest request, Long userId) {
        List<Player> players = new ArrayList<>();
        for (Long categoryId : request.categories()) {
            PlayerRequest playerRequest = new PlayerRequest(
                    request.male(),
                    request.tournamentContact(),
                    categoryId
            );
            players.add(createPlayer(playerRequest, userId));
        }

        return players;
    }

    @Transactional
    public List<PlayerResponse> joinTournamentParent(JoinTournamentRequestParent request, Long userId) {
        Tournament tournament = tournamentFinder.getTournamentByCodeOrThrow(request.tournamentCode());
        if (!tournament.getStage().equals(Stage.REGISTRATION))
            throw new ForbiddenException("Registration for " + tournament.getName() + " has now closed");

        if (observerFinder.isObserver(tournament.getId(), userId)) {
            throw new ConflictException("You are already an observer in this tournament");
        }

        for (Long categoryId : request.categories()) {
            if (tournament.getCategories().stream().noneMatch(c -> c.getId().equals(categoryId)))
                throw new GenericBadRequestException("CategoryId is not part of tournament");

            if (playerFinder.isPlayerInCategory(userId, categoryId)) {
                throw new ConflictException(
                        "You are already part of category: "
                                + categoryFinder.getCategoryOrThrow(categoryId).getName().getDisplayName()
                                + " (" + categoryId + ")"
                );
            }
        }

        TournamentContact tournamentContact =
                tournament.isShowMobile()
                        ? tournamentContactService.create(new TournamentContactRequest(
                        tournament,
                        userFinder.getUserOrThrow(userId),
                        request.mobCode().trim(),
                        request.mobile().trim()
                    )
                ) : null;

        List<Player> players = joinTournament(new JoinTournamentRequest(
                request.tournamentCode().trim(),
                request.male(),
                tournamentContact,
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
    public PlayerResponseLite updateRank(Long id, PlayerUpdateRankRequest request, Long userId) {
        Player player = playerFinder.getPlayerOrThrow(id);
        playerFinder.assertHost(player, userId);

        playerMapper.updateRankEntity(request, player);

        Player savedPlayer = playerRepository.save(player);
        return playerMapper.toResponseLite(savedPlayer);
    }

    @Transactional
    public PlayerResponseLite updateSeeded(Long id, PlayerUpdateSeededRequest request, Long userId) {
        Player player = playerFinder.getPlayerOrThrow(id);
        playerFinder.assertHost(player, userId);

        playerMapper.updateSeededEntity(request, player);

        Player savedPlayer = playerRepository.save(player);
        return playerMapper.toResponseLite(savedPlayer);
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

        if (!player.getCategory().getTournament().getStage().equals(Stage.REGISTRATION)) {
            throw new ConflictException("Tournament is not in REGISTRATION stage.");
        }

        playerRepository.delete(player);
    }
}
