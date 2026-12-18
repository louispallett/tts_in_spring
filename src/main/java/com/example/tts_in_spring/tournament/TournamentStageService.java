package com.example.tts_in_spring.tournament;

import com.example.tts_in_spring.category.Category;
import com.example.tts_in_spring.category.CategoryType;
import com.example.tts_in_spring.exception.IllegalStageException;
import com.example.tts_in_spring.match.Match;
import com.example.tts_in_spring.match.State;
import com.example.tts_in_spring.notification.NotificationService;
import com.example.tts_in_spring.player.Player;
import com.example.tts_in_spring.tournament.dto.TournamentResponseLite;
import com.example.tts_in_spring.tournament.dto.CategoryValidation;
import com.example.tts_in_spring.tournament.dto.ValidateResponse;
import com.example.tts_in_spring.tournament.dto.ValidationProblem;
import com.example.tts_in_spring.tournament.dto.ValidationRule;
import com.example.tts_in_spring.tournament_contact.TournamentContactService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class TournamentStageService {
    private final TournamentRepository tournamentRepository;
    private final TournamentMapper tournamentMapper;
    private final TournamentFinder tournamentFinder;
    private final NotificationService notificationService;
    private final TournamentContactService tournamentContactService;

    private static final int DOUBLES_MIN_PLAYERS = 8;
    private static final int SINGLES_MIN_PLAYERS = 4;

    @Transactional(readOnly = true)
    public ValidateResponse validate(Long id, Long userId) {
        Tournament tournament = tournamentFinder.getTournamentOrThrow(id);
        tournamentFinder.assertHost(tournament, userId);

        List<CategoryValidation> categories = tournament.getCategories().stream()
                .map(TournamentStageService::validateCategory)
                .toList();

        return new ValidateResponse(
                categories.stream().allMatch(CategoryValidation::valid),
                categories
        );
    }

    private static CategoryValidation validateCategory(Category category) {
        CategoryType type = category.getCategoryType();
        String name = type.getDisplayName();
        int players = category.getPlayers().size();
        int males = (int) category.getPlayers().stream().filter(Player::isMale).count();
        int females = players - males;

        List<ValidationProblem> problems = new ArrayList<>();

        if (category.isDoubles()) {
            if (players < DOUBLES_MIN_PLAYERS) {
                problems.add(new ValidationProblem(
                        ValidationRule.DOUBLES_MIN_PLAYERS,
                        name + " has " + players + " players. Doubles categories need at least " + DOUBLES_MIN_PLAYERS + "."
                ));
            }
            if (players % 2 != 0) {
                problems.add(new ValidationProblem(
                        ValidationRule.DOUBLES_EVEN_PLAYERS,
                        name + " has " + players + " players. Doubles categories need an even number of players."
                ));
            }
        } else if (players < SINGLES_MIN_PLAYERS) {
            problems.add(new ValidationProblem(
                    ValidationRule.SINGLES_MIN_PLAYERS,
                    name + " has " + players + " players. Singles categories need at least " + SINGLES_MIN_PLAYERS + "."
            ));
        }

        if (type == CategoryType.MIXED_DOUBLES && males != females) {
            problems.add(new ValidationProblem(
                    ValidationRule.MIXED_GENDER_BALANCE,
                    name + " has " + males + " male and " + females + " female players. It needs the same number of each."
            ));
        }

        return new CategoryValidation(
                category.getId(),
                type,
                name,
                players,
                males,
                females,
                problems.isEmpty(),
                List.copyOf(problems)
        );
    }

    private void validateNextTransition(Tournament tournament) {
        switch (tournament.getStage()) {
            case REGISTRATION_CLOSED -> {
                ValidateResponse response = validate(tournament.getId(), tournament.getHost().getId());

                if (!response.valid()) {
                    String failing = response.categories().stream()
                            .filter(category -> !category.valid())
                            .map(CategoryValidation::name)
                            .collect(Collectors.joining(", "));

                    throw new IllegalStageException("Tournament invalid for stage DRAW. Categories with problems: " + failing);
                }
            }
            case DRAW -> {
                for (Category category : tournament.getCategories()) {
                    if (category.getMatches().isEmpty()) {
                        throw new IllegalStageException("Tournament invalid for stage PLAY");
                    }
                }
            }
            case PLAY -> {
                for (Category category : tournament.getCategories()) {
                    List<Match> unfinishedMatches = category.getMatches().stream().filter(m -> m.getState().equals(State.SCHEDULED)).toList();
                    if (!unfinishedMatches.isEmpty()) {
                        throw new IllegalStageException("This tournament still has unfinished matches. Submit scores for all matches to finish tournament");
                    }
                }
            }
        }
    }

    private void validatePreviousTransition(Tournament tournament) {
        switch (tournament.getStage()) {
            case DRAW -> {
                for (Category category : tournament.getCategories()) {
                    if (!category.getTeams().isEmpty() || !category.getMatches().isEmpty()) {
                        throw new IllegalStageException("Tournament invalid for stage REGISTRATION_CLOSED");
                    }
                }
            }
            case PLAY -> {
                for (Category category : tournament.getCategories()) {
                    List<Match> finishedMatches = category.getMatches().stream().filter(m -> m.getState().equals(State.SCORE_DONE)).toList();
                    if (!finishedMatches.isEmpty()) {
                        throw new IllegalStageException("Tournament invalid for stage DRAW");
                    }
                }
            }
        }
    }


    @Transactional
    public TournamentResponseLite nextStage(Long id, Long userId) {
        Tournament tournament = tournamentFinder.getTournamentOrThrow(id);
        tournamentFinder.assertHost(tournament, userId);

        Stage current = tournament.getStage();

        Stage next = switch (current) {
            case REGISTRATION -> Stage.REGISTRATION_CLOSED;
            case REGISTRATION_CLOSED -> Stage.DRAW;
            case DRAW -> Stage.PLAY;
            case PLAY -> Stage.FINISHED;
            case FINISHED -> throw new IllegalStageException("Tournament is already at final stage");
        };

        validateNextTransition(tournament);

        if (next == Stage.FINISHED) {
            finish(tournament, false);
        } else {
            tournament.setStage(next);
            notificationService.handleNotificationForStage(tournament);
        }

        return tournamentMapper.toResponseLite(tournamentRepository.save(tournament));
    }

    // Ends the tournament now, whatever its stage, skipping the usual transition checks.
    @Transactional
    public TournamentResponseLite forceFinish(Long id, Long userId) {
        Tournament tournament = tournamentFinder.getTournamentOrThrow(id);
        tournamentFinder.assertHost(tournament, userId);

        if (tournament.getStage() == Stage.FINISHED) {
            throw new IllegalStageException("Tournament is already finished");
        }

        finish(tournament, true);

        return tournamentMapper.toResponseLite(tournamentRepository.save(tournament));
    }

    private void finish(Tournament tournament, boolean early) {
        tournament.setStage(Stage.FINISHED);

        if (early) {
            notificationService.handleTournamentFinishedEarlyNotification(tournament);
        } else {
            notificationService.handleNotificationForStage(tournament);
        }

        // Deletes all TournamentContacts associated with this tournament to stop the need to save mobiles perpetually.
        // Keep this last: the bulk delete flushes pending changes and then clears the persistence context.
        tournamentContactService.deleteAllByTournament(tournament.getId());
    }

    @Transactional
    public TournamentResponseLite previousStage(Long id, Long userId) {
        Tournament tournament = tournamentFinder.getTournamentOrThrow(id);
        tournamentFinder.assertHost(tournament, userId);

        Stage current = tournament.getStage();

        Stage prev = switch (current) {
            case REGISTRATION -> throw new IllegalStageException("Tournament already at first stage");
            case REGISTRATION_CLOSED -> Stage.REGISTRATION;
            case DRAW -> Stage.REGISTRATION_CLOSED;
            case PLAY -> Stage.DRAW;
            case FINISHED -> throw new IllegalStageException("Tournament finished - cannot move back to PLAY stage");
        };

        validatePreviousTransition(tournament);

        tournament.setStage(prev);
        return tournamentMapper.toResponseLite(tournamentRepository.save(tournament));
    }
}
