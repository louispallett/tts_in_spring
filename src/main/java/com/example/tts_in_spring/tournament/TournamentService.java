package com.example.tts_in_spring.tournament;

import com.example.tts_in_spring.category.Type;
import com.example.tts_in_spring.category.dto.CategoryRequest;
import com.example.tts_in_spring.category.CategoryService;
import com.example.tts_in_spring.exception.ForbiddenException;
import com.example.tts_in_spring.observer.ObserverFinder;
import com.example.tts_in_spring.player.PlayerFinder;
import com.example.tts_in_spring.tournament.dto.*;
import com.example.tts_in_spring.user.User;
import com.example.tts_in_spring.user.UserFinder;
import lombok.RequiredArgsConstructor;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.text.Normalizer;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class TournamentService {
    private final TournamentRepository tournamentRepository;
    private final UserFinder userFinder;
    private final PlayerFinder playerFinder;
    private final TournamentMapper tournamentMapper;
    private final CategoryService categoryService;
    private final TournamentFinder tournamentFinder;
    private final ObserverFinder observerFinder;


    private static final SecureRandom SECURE_RANDOM = new SecureRandom();
    private static final String ALPHABET = "abcdefghijklmnopqrstuvwxyz0123456789";

    private static String generateRandomString() {
        int len = 12;
        StringBuilder sb = new StringBuilder(len);

        for (int i = 0; i < len; i++) {
            sb.append(ALPHABET.charAt(SECURE_RANDOM.nextInt(ALPHABET.length())));
        }

        return sb.toString();
    }

    private static final int PREFIX_MAX_LENGTH = 8;

    // Format: "<prefix>_<12 random chars>", e.g. "brooklyn_k3x9a0q2m7pz", all lowercase.
    public String generateCode(String name) {
        String prefix = codePrefix(name);
        String random = generateRandomString();
        return prefix.isEmpty() ? random : prefix + "_" + random;
    }

    static String codePrefix(String name) {
        if (name == null) return "";

        String firstWord = name.trim().split("\\s+")[0];
        String plain = Normalizer.normalize(firstWord, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]", "");

        return plain.length() > PREFIX_MAX_LENGTH ? plain.substring(0, PREFIX_MAX_LENGTH) : plain;
    }

    private String generateUniqueCode(String name) {
        String code;
        do {
            code = generateCode(name);
        } while (tournamentRepository.existsByCode(code));
        return code;
    }

    @Transactional(readOnly = true)
    public List<TournamentResponse> getAll() {
        return tournamentRepository.findAll()
                .stream()
                .map(tournamentMapper::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public TournamentResponse getById(Long id, Long userId) {
        Tournament tournament = tournamentFinder.getTournamentOrThrow(id);

        // Only the host gets the join code
        if (userId.equals(tournament.getHost().getId())) return tournamentMapper.toHostResponse(tournament);

        boolean isPlayer = tournament.getCategories().stream()
                .flatMap(category -> category.getPlayers().stream())
                        .anyMatch(player -> player.getUser().getId().equals(userId));

        boolean isObserver = tournament.getObservers().stream()
                .anyMatch(observer -> (
                        observer.getTournament().equals(tournament) && observer.getUser().getId().equals(userId)
                ));

        if (isPlayer || isObserver) return tournamentMapper.toResponse(tournament);

        throw new ForbiddenException("You are not a host or player of this tournament");
    }

    @Transactional(readOnly = true)
    public List<TournamentResponseLite> getHosting(Long userId) {
        User user = userFinder.getUserOrThrow(userId);
        return user.getTournaments()
                .stream()
                .map(tournamentMapper::toResponseLite)
                .sorted(Comparator.comparing(TournamentResponseLite::dateCreated).reversed())
                .toList();
    }

    @Transactional(readOnly = true)
    public List<TournamentResponseLite> getPlaying(Long userId) {
        userFinder.getUserOrThrow(userId);

        return playerFinder.getPlayingTournaments(userId)
                .stream()
                .map(tournamentMapper::toResponseLite)
                .sorted(Comparator.comparing(TournamentResponseLite::dateCreated).reversed())
                .toList();
    }

    @Transactional(readOnly = true)
    public List<TournamentResponseLite> getObserving(Long userId) {
        userFinder.getUserOrThrow(userId);

        return observerFinder.getObservingTournaments(userId)
                .stream()
                .map(tournamentMapper::toResponseLite)
                .sorted(Comparator.comparing(TournamentResponseLite::dateCreated).reversed())
                .toList();
    }

    @Transactional
    public TournamentResponseLite create(TournamentRequest request, Long userId) {
        User user = userFinder.getUserOrThrow(userId);

        Tournament newTournament = tournamentMapper.toEntity(request);
        newTournament.setName(request.name().trim());
        newTournament.setHost(user);
        newTournament.setCode(generateUniqueCode(newTournament.getName()));

        Tournament savedTournament = tournamentRepository.save(newTournament);

        if (request.men_singles()) categoryService.create(
                new CategoryRequest(Type.MEN_SINGLES, savedTournament.getId()), userId
        );

        if (request.men_doubles()) categoryService.create(
                new CategoryRequest(Type.MEN_DOUBLES, savedTournament.getId()), userId
        );

        if (request.women_singles()) categoryService.create(
                new CategoryRequest(Type.WOMEN_SINGLES, savedTournament.getId()), userId
        );

        if (request.women_doubles()) categoryService.create(
                new CategoryRequest(Type.WOMEN_DOUBLES, savedTournament.getId()), userId
        );

        if (request.mix_doubles()) categoryService.create(
                new CategoryRequest(Type.MIXED_DOUBLES, savedTournament.getId()), userId
        );

        return tournamentMapper.toResponseLite(savedTournament);
    }

    @Transactional
    public TournamentResponseLite updateName(Long id, TournamentNameUpdateRequest request, Long userId) {
        Tournament existingTournament = tournamentFinder.getTournamentOrThrow(id);
        tournamentFinder.assertHost(existingTournament, userId);

        tournamentMapper.updateNameEntity(request, existingTournament);

        Tournament savedTournament = tournamentRepository.save(existingTournament);
        return tournamentMapper.toResponseLite(savedTournament);
    }

    @Transactional
    public TournamentCodeResponse regenerateCode(Long id, Long userId) {
        Tournament tournament = tournamentFinder.getTournamentOrThrow(id);
        tournamentFinder.assertHost(tournament, userId);

        tournament.setCode(generateUniqueCode(tournament.getName()));

        Tournament savedTournament = tournamentRepository.save(tournament);
        return new TournamentCodeResponse(savedTournament.getCode());
    }

    @Transactional(readOnly = true)
    public TournamentResponseLite checkCode(TournamentCheckCodeRequest request) {
        Tournament tournament = tournamentFinder.getTournamentByCodeOrThrow(request.code());

        return tournamentMapper.toResponseLite(tournament);
    }

    @Transactional
    public void delete(Long id, Long userId) {
        Tournament tournament = tournamentFinder.getTournamentOrThrow(id);
        tournamentFinder.assertHost(tournament, userId);

        tournamentRepository.delete(tournament);
    }
}
