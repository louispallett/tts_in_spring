package com.example.tts_in_spring.workflow;

import com.example.tts_in_spring.category.Category;
import com.example.tts_in_spring.category.CategoryType;
import com.example.tts_in_spring.emailer.EmailerService;
import com.example.tts_in_spring.match.Match;
import com.example.tts_in_spring.match.MatchGenerationService;
import com.example.tts_in_spring.match.MatchScoreSubmissionService;
import com.example.tts_in_spring.match.dto.SubmitScoreRequest;
import com.example.tts_in_spring.notification.NotificationService;
import com.example.tts_in_spring.participant.Participant;
import com.example.tts_in_spring.participant.ParticipantMapper;
import com.example.tts_in_spring.participant.dto.ParticipantSubmitScoreRequest;
import com.example.tts_in_spring.player.Player;
import com.example.tts_in_spring.player_details.PlayerDetails;
import com.example.tts_in_spring.team.TeamService;
import com.example.tts_in_spring.team.dto.TeamsRequest;
import com.example.tts_in_spring.tournament.Stage;
import com.example.tts_in_spring.tournament.Tournament;
import com.example.tts_in_spring.user.User;
import jakarta.persistence.EntityManager;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.ArrayList;
import java.util.List;

/* Runs the tournament workflow through the real services, mappers and repositories, on H2. Only notifications and emails
 * are mocked. The service tests mock each other, so they can't catch problems between services.
 *
 * Each step ends with flushAndClear(), so the next one reads from the database, like a new request would.
 */
@DataJpaTest(includeFilters = @ComponentScan.Filter(
        type = FilterType.REGEX,
        pattern = "com\\.example\\.tts_in_spring\\."
                + "(category|match|observer|participant|player|player_details|score|team|tournament|tournament_contact)"
                + "\\.\\w+(Service|Finder|MapperImpl)"
                + "|com\\.example\\.tts_in_spring\\.(user\\.User(Finder|MapperImpl)|post\\.PostMapperImpl)"
))
abstract class WorkflowTestBase {
    @MockitoBean
    protected NotificationService notificationService;

    @MockitoBean
    protected EmailerService emailerService;

    // Only needed to create UserFinder
    @MockitoBean
    protected BCryptPasswordEncoder passwordEncoder;

    @Autowired
    protected EntityManager em;

    @Autowired
    protected TeamService teamService;

    @Autowired
    protected MatchGenerationService matchGenerationService;

    @Autowired
    protected MatchScoreSubmissionService matchScoreSubmissionService;

    @Autowired
    protected ParticipantMapper participantMapper;

    private int userCount = 0;

    protected void flushAndClear() {
        em.flush();
        em.clear();
    }

    protected <T> T find(Class<T> type, Long id) {
        return em.find(type, id);
    }

    protected User createUser(String firstName) {
        User user = new User();
        user.setFirstName(firstName);
        user.setLastName("Test");
        user.setEmail("user" + (++userCount) + "@example.com");
        user.setPassword("secret");
        em.persist(user);
        return user;
    }

    protected Category createCategory(CategoryType type, Stage stage) {
        Tournament tournament = new Tournament();
        tournament.setName("Workflow");
        tournament.setStage(stage);
        tournament.setHost(createUser("Host"));
        tournament.setCode("workflow_" + (++userCount));
        em.persist(tournament);

        Category category = new Category();
        category.setCategoryType(type);
        category.setTournament(tournament);
        em.persist(category);
        return category;
    }

    protected Player addPlayer(Category category, String firstName, boolean male, int rank) {
        PlayerDetails details = new PlayerDetails();
        details.setUser(createUser(firstName));
        details.setTournament(category.getTournament());
        details.setMale(male);
        details.setRank(rank);
        em.persist(details);

        Player player = new Player();
        player.setPlayerDetails(details);
        player.setCategory(category);
        em.persist(player);
        return player;
    }

    // Players named P1, P2, ... with a matching rank, so P1 is the top player.
    protected List<Player> addPlayers(Category category, int count) {
        List<Player> players = new ArrayList<>();
        for (int i = 1; i <= count; i++) {
            players.add(addPlayer(category, "P" + i, true, i));
        }
        return players;
    }

    protected Long hostId(Long categoryId) {
        return find(Category.class, categoryId).getTournament().getHost().getId();
    }

    protected Long userId(Long playerId) {
        return find(Player.class, playerId).getPlayerDetails().getUser().getId();
    }

    protected Stage stage(Long categoryId) {
        return find(Category.class, categoryId).getTournament().getStage();
    }

    protected void setStage(Long categoryId, Stage stage) {
        find(Category.class, categoryId).getTournament().setStage(stage);
        flushAndClear();
    }

    protected void saveTeams(Long categoryId, List<List<Long>> pairs) {
        teamService.save(categoryId, new TeamsRequest(pairs), hostId(categoryId));
        flushAndClear();
    }

    // By reflection, as generateMatchesParent is package-private
    protected void generateMatches(Long categoryId) {
        ReflectionTestUtils.invokeMethod(matchGenerationService, "generateMatchesParent", categoryId, hostId(categoryId));
        flushAndClear();
    }

    protected List<Match> matches(Long categoryId, String round) {
        return em.createQuery(
                        "select m from Match m where m.category.id = :categoryId and m.tournamentRoundText = :round order by m.id",
                        Match.class
                )
                .setParameter("categoryId", categoryId)
                .setParameter("round", round)
                .getResultList();
    }

    protected List<String> names(Match match) {
        return match.getParticipants().stream().map(participantMapper::getParticipantName).toList();
    }

    protected Match matchOf(Long categoryId, String round, String name) {
        return matches(categoryId, round).stream()
                .filter(match -> names(match).stream().anyMatch(n -> n.contains(name + " Test")))
                .findFirst()
                .orElseThrow(() -> new AssertionError(name + " has no match in round " + round));
    }

    // A result where the participant whose name contains winnerName wins.
    protected SubmitScoreRequest result(Match match, String winnerName, String winnerScore, String loserScore) {
        List<ParticipantSubmitScoreRequest> participants = new ArrayList<>();
        for (Participant participant : match.getParticipants()) {
            boolean winner = participantMapper.getParticipantName(participant).contains(winnerName + " Test");
            participants.add(new ParticipantSubmitScoreRequest(participant.getId(), winner ? winnerScore : loserScore, winner));
        }
        return new SubmitScoreRequest(participants);
    }

    protected void submitWin(Long categoryId, String round, String winnerName, Long userId) {
        Match match = matchOf(categoryId, round, winnerName);
        matchScoreSubmissionService.submitScore(match.getId(), result(match, winnerName, "6-6", "0-0"), userId);
        flushAndClear();
    }

    protected void submitWin(Long categoryId, String round, String winnerName) {
        submitWin(categoryId, round, winnerName, hostId(categoryId));
    }
}
