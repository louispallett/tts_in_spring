package com.example.tts_in_spring.notification;

import com.example.tts_in_spring.category.Category;
import com.example.tts_in_spring.category.CategoryTestBuilder;
import com.example.tts_in_spring.category.CategoryType;
import com.example.tts_in_spring.emailer.EmailerService;
import com.example.tts_in_spring.match.Match;
import com.example.tts_in_spring.match.MatchTestBuilder;
import com.example.tts_in_spring.notification.dto.NotificationRequest;
import com.example.tts_in_spring.participant.ParticipantTestBuilder;
import com.example.tts_in_spring.player.Player;
import com.example.tts_in_spring.player.PlayerStatus;
import com.example.tts_in_spring.player.PlayerTestBuilder;
import com.example.tts_in_spring.team.Team;
import com.example.tts_in_spring.team.TeamTestBuilder;
import com.example.tts_in_spring.user.User;
import com.example.tts_in_spring.user.UserFinder;
import com.example.tts_in_spring.user.UserTestBuilder;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
public class NotificationServiceTest {
    @Mock
    private NotificationRepository notificationRepository;

    @Mock
    private NotificationMapper notificationMapper;

    @Mock
    private NotificationFinder notificationFinder;

    @Mock
    private EmailerService emailerService;

    @Mock
    private UserFinder userFinder;

    @InjectMocks
    private NotificationService notificationService;

    // The text each user was sent, by first name
    private final Map<String, String> sent = new HashMap<>();

    private final Category doubles = CategoryTestBuilder.aCategory().withName(CategoryType.MEN_DOUBLES).build();

    @BeforeEach
    void setUp() {
        when(notificationMapper.toEntity(any())).thenAnswer(invocation -> {
            NotificationRequest request = invocation.getArgument(0);
            Notification notification = new Notification();
            notification.setText(request.text());
            notification.setType(request.type());
            return notification;
        });
        when(notificationRepository.save(any())).thenAnswer(invocation -> {
            Notification notification = invocation.getArgument(0);
            sent.put(notification.getUser().getFirstName(), notification.getText());
            return notification;
        });
    }

    private Player player(Long id, String firstName) {
        User user = UserTestBuilder.aUser().withId(id).withFirstName(firstName).build();
        return PlayerTestBuilder.aPlayer().withId(id).withUser(user).withCategory(doubles).build();
    }

    private Team team(Player first, Player second) {
        Team team = TeamTestBuilder.aTeam().withCategory(doubles).build();
        team.getPlayers().addAll(List.of(first, second));
        return team;
    }

    private Match match(Team first, Team second) {
        Match match = MatchTestBuilder.aMatch().withCategory(doubles).build();
        match.getParticipants().add(ParticipantTestBuilder.aParticipant().withTeam(first).withMatch(match).build());
        match.getParticipants().add(ParticipantTestBuilder.aParticipant().withTeam(second).withMatch(match).build());
        return match;
    }

    @Test
    void handleSubstitutionNotification_tellsTheOutgoingPlayerTheReserveAndEveryoneElseInTheMatch() {
        Player outgoing = player(11L, "Injured");
        Player reserve = player(12L, "Reserve");
        Match match = match(team(player(13L, "Partner"), reserve), team(player(14L, "OpponentA"), player(15L, "OpponentB")));

        notificationService.handleSubstitutionNotification(outgoing, reserve, match);

        assertThat(sent).containsOnlyKeys("Injured", "Reserve", "Partner", "OpponentA", "OpponentB");
        assertThat(sent.get("Injured"))
                .isEqualTo("You have been withdrawn from Men's Doubles in the tournament Test Tournament, and replaced by Reserve Doe");
        assertThat(sent.get("Reserve"))
                .isEqualTo("You have been brought in from reserve to replace Injured Doe in Men's Doubles in the tournament Test Tournament");
        assertThat(sent.get("Partner"))
                .isEqualTo("Reserve Doe has replaced Injured Doe in your match in Men's Doubles in the tournament Test Tournament")
                .isEqualTo(sent.get("OpponentA"))
                .isEqualTo(sent.get("OpponentB"));
    }

    @Test
    void handlePlayerStatusNotification_saysWhetherThePlayerIsInReserve() {
        Player player = player(11L, "Player");

        player.setStatus(PlayerStatus.RESERVE);
        notificationService.handlePlayerStatusNotification(player);
        assertThat(sent.get("Player")).isEqualTo("You have been placed in reserve for Men's Doubles in the tournament Test Tournament");

        player.setStatus(PlayerStatus.ACTIVE);
        notificationService.handlePlayerStatusNotification(player);
        assertThat(sent.get("Player"))
                .isEqualTo("You are no longer in reserve, and will be playing in Men's Doubles in the tournament Test Tournament");
    }

    @Test
    void handleScoreCorrectionNotification_tellsEveryPlayerInTheMatch() {
        User host = UserTestBuilder.aUser().withFirstName("Host").build();
        when(userFinder.getUserOrThrow(host.getId())).thenReturn(host);
        Match match = match(team(player(11L, "A"), player(12L, "B")), team(player(13L, "C"), player(14L, "D")));

        notificationService.handleScoreCorrectionNotification(match, host.getId());

        assertThat(sent).containsOnlyKeys("A", "B", "C", "D");
        assertThat(sent.get("A"))
                .isEqualTo("Host Doe has corrected the score for your Men's Doubles match in the tournament Test Tournament");
    }
}
