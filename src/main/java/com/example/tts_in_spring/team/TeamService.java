package com.example.tts_in_spring.team;

import com.example.tts_in_spring.category.Category;
import com.example.tts_in_spring.category.CategoryFinder;
import com.example.tts_in_spring.exception.ForbiddenException;
import com.example.tts_in_spring.exception.GenericBadRequestException;
import com.example.tts_in_spring.exception.TeamGenerationException;
import com.example.tts_in_spring.player.Player;
import com.example.tts_in_spring.player.PlayerFinder;
import com.example.tts_in_spring.player.PlayerMapper;
import com.example.tts_in_spring.player.PlayerService;
import com.example.tts_in_spring.player.dto.AddTeamRequest;
import com.example.tts_in_spring.player.dto.PlayerHostResponse;
import com.example.tts_in_spring.team.dto.TeamRequest;
import com.example.tts_in_spring.team.dto.TeamResponse;
import com.example.tts_in_spring.team.dto.TeamResponseLite;
import com.example.tts_in_spring.team.dto.TeamsRequest;
import com.example.tts_in_spring.tournament.Stage;
import com.example.tts_in_spring.tournament.TournamentFinder;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Service
@RequiredArgsConstructor
public class TeamService {
    private final TeamRepository teamRepository;
    private final TeamMapper teamMapper;
    private final TeamFinder teamFinder;
    private final TournamentFinder tournamentFinder;
    private final PlayerMapper playerMapper;
    private final PlayerService playerService;
    private final CategoryFinder categoryFinder;
    private final PlayerFinder playerFinder;

    @Transactional(readOnly = true)
    public List<TeamResponse> getAll() {
        return teamRepository.findAll()
                .stream()
                .map(teamMapper::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public TeamResponse getById(Long id, Long userId) {
        Team team = teamFinder.getTeamOrThrow(id);

        boolean isHost = team.getCategory()
                .getTournament()
                .getHost()
                .getId()
                .equals(userId);

        boolean isTeamMember = team.getPlayers().stream()
                .anyMatch(p -> p.getPlayerDetails().getUser().getId().equals(userId));

        if (isHost || isTeamMember) {
            return teamMapper.toResponse(team);
        }

        throw new ForbiddenException();
    }

    @Transactional(readOnly = true)
    public List<TeamResponse> getUserTeamsByTournament(Long tournamentId, Long userId) {
        List<Player> players = playerFinder.getUserPlayersInTournament(userId, tournamentId);
        List<Team> teams = players.stream()
                .map(Player::getTeam)
                .filter(Objects::nonNull)
                .toList();

        return teams.stream().map(teamMapper::toResponse).toList();
    }

    public List<List<Player>> generateMixed(List<Player> players) {
        if (players.size() % 2 != 0) throw new TeamGenerationException("Players are not an even number");

        List<Player> maleSeeded = new ArrayList<>(players.stream().filter(p -> p.getPlayerDetails().isMale() && p.getPlayerDetails().isSeeded()).toList());
        List<Player> maleNonSeeded = new ArrayList<>(players.stream().filter(p -> p.getPlayerDetails().isMale() && !p.getPlayerDetails().isSeeded()).toList());
        List<Player> femaleSeeded = new ArrayList<>(players.stream().filter(p -> !p.getPlayerDetails().isMale() && p.getPlayerDetails().isSeeded()).toList());
        List<Player> femaleNonSeeded = new ArrayList<>(players.stream().filter(p -> !p.getPlayerDetails().isMale() && !p.getPlayerDetails().isSeeded()).toList());

        Collections.shuffle(maleSeeded);
        Collections.shuffle(maleNonSeeded);
        Collections.shuffle(femaleSeeded);
        Collections.shuffle(femaleNonSeeded);

        Queue<Player> maleSeededQueue = new ArrayDeque<>(maleSeeded);
        Queue<Player> maleNonSeededQueue = new ArrayDeque<>(maleNonSeeded);
        Queue<Player> femaleSeededQueue = new ArrayDeque<>(femaleSeeded);
        Queue<Player> femaleNonSeededQueue = new ArrayDeque<>(femaleNonSeeded);

        List<List<Player>> teams = new ArrayList<>();

        while(!maleSeededQueue.isEmpty() && !femaleNonSeededQueue.isEmpty()) {
            teams.add(List.of(maleSeededQueue.poll(), femaleNonSeededQueue.poll()));
        }

        while(!femaleSeededQueue.isEmpty() && !maleNonSeededQueue.isEmpty()) {
            teams.add(List.of(femaleSeededQueue.poll(), maleNonSeededQueue.poll()));
        }

        boolean seededHeavy = maleSeeded.size() + femaleSeeded.size() > maleNonSeeded.size() + femaleNonSeeded.size();

        if (seededHeavy) {
            while (!maleSeededQueue.isEmpty() && !femaleSeededQueue.isEmpty()) {
                teams.add(List.of(maleSeededQueue.poll(), femaleSeededQueue.poll()));
            }
        } else {
            while (!maleNonSeededQueue.isEmpty() && !femaleNonSeededQueue.isEmpty()) {
                teams.add(List.of(maleNonSeededQueue.poll(), femaleNonSeededQueue.poll()));
            }
        }

        return teams;
    }

    public List<List<Player>> generateDoubles(List<Player> players) {
        if (players.size() % 2 != 0) throw new TeamGenerationException("Players are not an even number");

        List<Player> seeded = new ArrayList<>(players.stream().filter(p -> p.getPlayerDetails().isSeeded()).toList());
        List<Player> nonSeeded = new ArrayList<>(players.stream().filter(p -> !p.getPlayerDetails().isSeeded()).toList());

        Collections.shuffle(seeded);
        Collections.shuffle(nonSeeded);

        Queue<Player> seededQueue = new ArrayDeque<>(seeded);
        Queue<Player> nonSeededQueue = new ArrayDeque<>(nonSeeded);

        List<List<Player>> teams = new ArrayList<>();

        while (!seededQueue.isEmpty() && !nonSeededQueue.isEmpty()) {
            teams.add(List.of(seededQueue.poll(), nonSeededQueue.poll()));
        }

        if (seededQueue.size() > 1) {
            while (!seededQueue.isEmpty()) {
                teams.add(List.of(seededQueue.poll(), seededQueue.poll()));
            }
        } else {
            while (nonSeededQueue.size() > 1) {
                teams.add(List.of(nonSeededQueue.poll(), nonSeededQueue.poll()));
            }

        }

        return teams;
    }

    public List<List<PlayerHostResponse>> generate(Long categoryId, Long userId) {
        Category category = categoryFinder.getCategoryOrThrow(categoryId);
        categoryFinder.assertHost(category, userId);
        tournamentFinder.assertStage(category.getTournament().getStage(), Stage.DRAW);

        if (!category.isDoubles()) throw new GenericBadRequestException("Cannot create teams for a singles tournament");

        List<List<Player>> teams;

        if (category.getCategoryType().requiresGenderBalance()) {
            teams = generateMixed(category.getPlayers());
        } else {
            teams = generateDoubles(category.getPlayers());
        }

        return teams.stream().map(
                t -> t.stream().map(
                        playerMapper::toHostResponse
                ).toList()
        ).toList();
    }

    @Transactional
    public List<TeamResponse> save(Long categoryId, TeamsRequest request, Long userId) {
        Category category = categoryFinder.getCategoryOrThrow(categoryId);
        categoryFinder.assertHost(category, userId);
        tournamentFinder.assertStage(category.getTournament().getStage(), Stage.DRAW);
        List<List<Long>> teams = request.teams();

        if (teams.size() != category.getPlayers().size() / 2) throw new TeamGenerationException("Incorrect number of teams");

        // Players come from the category as stored, never from the request, so a host can only pair this
        // category's players. Every pair is checked before anything is written.
        Map<Long, Player> categoryPlayers = new HashMap<>();
        for (Player player : category.getPlayers()) {
            categoryPlayers.put(player.getId(), player);
        }

        Set<Long> seen = new HashSet<>();
        List<List<Player>> pairs = new ArrayList<>();

        for (List<Long> team : teams) {
            List<Player> pair = new ArrayList<>();

            for (Long playerId : team) {
                if (!seen.add(playerId))
                    throw new TeamGenerationException("Player " + playerId + " appears in more than one team");

                Player player = categoryPlayers.get(playerId);

                if (player == null)
                    throw new TeamGenerationException("Player " + playerId + " is not in this category");
                if (player.getTeam() != null)
                    throw new TeamGenerationException("Player " + playerId + " is already part of a team");

                pair.add(player);
            }

            if (category.getCategoryType().requiresGenderBalance() && pair.getFirst().getPlayerDetails().isMale() == pair.getLast().getPlayerDetails().isMale())
                throw new TeamGenerationException(
                        "Players " + pair.getFirst().getId() + " and " + pair.getLast().getId()
                                + " must be one man and one woman for " + category.getCategoryType().getDisplayName()
                );

            pairs.add(pair);
        }

        List<Team> teamsFinal = new ArrayList<>();

        for (List<Player> pair : pairs) {
            Team newTeamMapped = teamMapper.toEntity(new TeamRequest(categoryId));
            newTeamMapped.setCategory(category);
            newTeamMapped.getPlayers().addAll(pair);
            teamsFinal.add(newTeamMapped);
            Team newTeam = teamRepository.save(newTeamMapped);

            for (Player player : pair) {
                playerService.addTeam(player.getId(), new AddTeamRequest(newTeam));
            }
        }

        List<Team> teamsSaved = teamRepository.saveAll(teamsFinal);

        return teamsSaved.stream().map(teamMapper::toResponse).toList();
    }

    @Transactional
    public TeamResponseLite create(TeamRequest teamRequest, Long userId) {
        Category category = categoryFinder.getCategoryOrThrow(teamRequest.categoryId());

        if (category.getTournament().getHost().getId().equals(userId)) {
            Team team = teamMapper.toEntity(teamRequest);
            team.setCategory(category);

            Team savedTeam = teamRepository.save(team);
            return teamMapper.toResponseLite(savedTeam);
        }

        throw new ForbiddenException();
    }

    @Transactional
    public void delete(Long id, Long userId) {
        Team team = teamFinder.getTeamOrThrow(id);
        teamFinder.assertHost(team, userId);

        teamRepository.delete(team);
    }
}
