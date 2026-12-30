package com.example.tts_in_spring.notification;

import com.example.tts_in_spring.emailer.EmailerService;
import com.example.tts_in_spring.match.Match;
import com.example.tts_in_spring.notification.dto.NotificationRequest;
import com.example.tts_in_spring.notification.dto.NotificationResponse;
import com.example.tts_in_spring.observer.Observer;
import com.example.tts_in_spring.player.Player;
import com.example.tts_in_spring.player.PlayerStatus;
import com.example.tts_in_spring.post.Post;
import com.example.tts_in_spring.tournament.Tournament;
import com.example.tts_in_spring.user.User;
import com.example.tts_in_spring.user.UserFinder;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Service
@RequiredArgsConstructor
public class NotificationService {
    private final NotificationRepository notificationRepository;
    private final NotificationMapper notificationMapper;
    private final NotificationFinder notificationFinder;
    private final EmailerService emailerService;
    private final UserFinder userFinder;

    @Transactional(readOnly = true)
    public List<NotificationResponse> getAllNotifications() {
        return notificationRepository.findAll()
                .stream()
                .map(notificationMapper::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<NotificationResponse> getUserNotifications(Long userId) {
        User user = userFinder.getUserOrThrow(userId);
        return user.getNotifications()
                .stream()
                .map(notificationMapper::toResponse)
                .sorted(Comparator.comparing(NotificationResponse::dateCreated).reversed())
                .toList();
    }

    @Transactional
    protected void create(NotificationRequest request, User user) {
        Notification notification = notificationMapper.toEntity(request);
        notification.setUser(user);

        notificationRepository.save(notification);

        if (user.isReceivesEmails()) {
            String html = """
                    <p>Dear <b>%s</b>,</p>
                    <p>You have a new notification.</p>
                    <p>%s.</p>
                    <p>Please note that you can alter your email preferences by logging into the application and navigating to <b>Settings</b> and then <b>Account</b>.</p>
                    <p>Please do not respond to this email.</p>
                    <p><i>Tennis Tournament Creator</i> by <b>Louis Pallett</b> is licensed under the GNU Affero General Public License.</p>
                    """
                    .formatted(
                            user.getFirstName(),
                            request.text()
                    );

            emailerService.sendEmail(
                    user.getEmail(),
                    "TTS: New Notification",
                    html
            );
        }
    }

    @Transactional
    public void handleWelcomeNotification(User user) {
        create(
                new NotificationRequest(
                        "Welcome to Tennis Tournament Creator! You have successfully registered your account",
                        NotificationType.WELCOME,
                        null,
                        null,
                        null
                ),
                user
        );
    }

    @Transactional
    public void handleJoinTournamentNotification(List<Player> players) {
        String categories = players.stream()
                .map(player -> player.getCategory().getCategoryType().getDisplayName())
                .collect(Collectors.joining(", "));

        Tournament tournament = players.getFirst().getCategory().getTournament();

        create(
                new NotificationRequest(
                        "You have joined the tournament " + tournament.getName()
                        + " in the following categories: " + categories + ".",
                        NotificationType.JOIN_TOURNAMENT,
                        tournament.getId(),
                        null,
                        null
                ),
                players.getFirst().getPlayerDetails().getUser()
        );
    }

    @Transactional
    public void handleCreateObserverNotification(Observer observer) {
        create(
                new NotificationRequest(
                        "Your have signed up as an OBSERVER to observer the tournament "
                        + observer.getTournament().getName() + ".",
                        NotificationType.JOIN_TOURNAMENT,
                        observer.getTournament().getId(),
                        null,
                        null
                ),
                observer.getUser()
        );
    }

    @Transactional
    public void handleResetPasswordNotification(User user) {
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss")
                .withZone(ZoneId.systemDefault());

        create(
                new NotificationRequest(
                        "Your password was changed in a reset request at " + formatter.format(Instant.now()),
                        NotificationType.PASSWORD_RESET,
                        null,
                        null,
                        null
                ),
                user
        );
    }

    private List<User> extractUsersFromTournament(Tournament tournament) {
        return tournament.getCategories().stream()
                .flatMap(category -> category.getPlayers().stream())
                .map(player -> player.getPlayerDetails().getUser())
                .collect(Collectors.toMap(
                        User::getId,
                        Function.identity(),
                        (existing, replacement) -> existing
                ))
                .values()
                .stream()
                .toList();
    }

    @Transactional
    public void handleNotificationForStage(Tournament tournament) {
        NotificationRequest request = new NotificationRequest(
                tournament.getHost().getFullName() + " updated the stage of "
                        + tournament.getName() + " to " + tournament.getStage().getDisplayStage(),
                NotificationType.TOURNAMENT_STAGE,
                tournament.getId(),
                null,
                null
        );

        for (User user : extractUsersFromTournament(tournament)) {
            create(request, user);
        }
    }

    @Transactional
    public void handleTournamentFinishedEarlyNotification(Tournament tournament) {
        NotificationRequest request = new NotificationRequest(
                tournament.getHost().getFullName() + " ended " + tournament.getName()
                        + " early. Any matches without a score will not be played.",
                NotificationType.TOURNAMENT_STAGE,
                tournament.getId(),
                null,
                null
        );

        for (User user : extractUsersFromTournament(tournament)) {
            create(request, user);
        }
    }

    @Transactional
    public void handlePostCreatedNotification(Post post) {
        NotificationRequest request = new NotificationRequest(
                post.getTournament().getHost().getFullName() + " has posted a new update for "
                + post.getTournament().getName(),
                NotificationType.POST_CREATED,
                post.getTournament().getId(),
                null,
                post.getId()
        );

        for (User user : extractUsersFromTournament(post.getTournament())) {
            create(request, user);
        }
    }

    @Transactional
    public void handleScoreSubmissionNotification(Match match, Long userId) {
        User user = userFinder.getUserOrThrow(userId);
        NotificationRequest request = new NotificationRequest(
                user.getFullName() + " has submitted a score for your "
                        + match.getCategory().getCategoryType().getDisplayName() + " match in the tournament "
                        + match.getCategory().getTournament().getName(),
                NotificationType.RESULT_SUBMITTED,
                match.getCategory().getTournament().getId(),
                match.getCategory().getId(),
                match.getId()
        );

        notifyMatchPlayers(match, request);
    }

    @Transactional
    public void handleScoreCorrectionNotification(Match match, Long userId) {
        User user = userFinder.getUserOrThrow(userId);
        NotificationRequest request = new NotificationRequest(
                user.getFullName() + " has corrected the score for your "
                        + match.getCategory().getCategoryType().getDisplayName() + " match in the tournament "
                        + match.getCategory().getTournament().getName(),
                NotificationType.RESULT_SUBMITTED,
                match.getCategory().getTournament().getId(),
                match.getCategory().getId(),
                match.getId()
        );

        notifyMatchPlayers(match, request);
    }

    // A player has been put in reserve, or taken back out of it
    @Transactional
    public void handlePlayerStatusNotification(Player player) {
        String text = player.getStatus() == PlayerStatus.RESERVE
                ? "You have been placed in reserve for "
                : "You are no longer in reserve, and will be playing in ";

        create(playerStatusRequest(player, text + describeCategory(player), null), player.getPlayerDetails().getUser());
    }

    // Tells the outgoing player, the reserve replacing them, and everyone else in the match
    @Transactional
    public void handleSubstitutionNotification(Player outgoing, Player reserve, Match match) {
        String outgoingName = outgoing.getPlayerDetails().getUser().getFullName();
        String reserveName = reserve.getPlayerDetails().getUser().getFullName();
        String category = describeCategory(outgoing);

        create(
                playerStatusRequest(outgoing, "You have been withdrawn from " + category + ", and replaced by " + reserveName, null),
                outgoing.getPlayerDetails().getUser()
        );

        for (Player player : playersOf(match)) {
            String text = player.getId().equals(reserve.getId())
                    ? "You have been brought in from reserve to replace " + outgoingName + " in " + category
                    : reserveName + " has replaced " + outgoingName + " in your match in " + category;

            create(playerStatusRequest(player, text, match.getId()), player.getPlayerDetails().getUser());
        }
    }

    private static NotificationRequest playerStatusRequest(Player player, String text, Long matchId) {
        return new NotificationRequest(
                text,
                NotificationType.PLAYER_STATUS,
                player.getCategory().getTournament().getId(),
                player.getCategory().getId(),
                matchId
        );
    }

    private static String describeCategory(Player player) {
        return player.getCategory().getCategoryType().getDisplayName()
                + " in the tournament " + player.getCategory().getTournament().getName();
    }

    private static List<Player> playersOf(Match match) {
        return match.getParticipants().stream()
                .flatMap(participant -> participant.getTeam() != null
                        ? participant.getTeam().getPlayers().stream()
                        : Stream.of(participant.getPlayer()))
                .toList();
    }

    private void notifyMatchPlayers(Match match, NotificationRequest request) {
        for (Player player : playersOf(match)) {
            create(request, player.getPlayerDetails().getUser());
        }
    }

    @Transactional
    public void delete(Long id, Long userId) {
        Notification notification = notificationFinder.getNotificationOrThrow(id);
        notificationFinder.assertUser(notification, userId);

        notificationRepository.delete(notification);
    }

    @Transactional
    public void deleteAll(Long userId) {
        notificationRepository.deleteAllByUserId(userId);
    }
}
