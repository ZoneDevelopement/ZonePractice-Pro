package dev.nandi0813.practice;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.nandi0813.api.Enum.DivisionName;
import dev.nandi0813.api.Enum.PlayerState;
import dev.nandi0813.api.Enum.WeightClass;
import dev.nandi0813.api.Interface.Match;
import dev.nandi0813.api.ZonePracticeApi;
import dev.nandi0813.practice.manager.arena.arenas.Arena;
import dev.nandi0813.practice.manager.fight.match.MatchManager;
import dev.nandi0813.practice.manager.fight.match.enums.MatchStatus;
import dev.nandi0813.practice.manager.ladder.abstraction.normal.NormalLadder;
import dev.nandi0813.practice.manager.ladder.enums.LadderType;
import dev.nandi0813.practice.manager.ladder.enums.WeightClassType;
import dev.nandi0813.practice.manager.matchhistory.MatchHistoryManager;
import dev.nandi0813.practice.manager.profile.Profile;
import dev.nandi0813.practice.manager.profile.ProfileManager;
import dev.nandi0813.practice.manager.profile.enums.ProfileStatus;
import dev.nandi0813.practice.testkit.Fixtures;
import dev.nandi0813.practice.testkit.PluginTestBase;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

final class ApiTest extends PluginTestBase {

    static NormalLadder ladder;
    static NormalLadder unrankedLadder;
    static Arena arena;

    @BeforeAll
    static void setUp() {
        ladder = Fixtures.ladder("ASword", LadderType.BASIC, WeightClassType.UNRANKED_AND_RANKED);
        unrankedLadder = Fixtures.ladder("AUnrankedOnly", LadderType.BASIC, WeightClassType.UNRANKED);
        arena = Fixtures.arena("AArena", ladder);
    }

    private static ZonePracticeApi api() {
        return server.getServicesManager().load(ZonePracticeApi.class);
    }

    @Test
    void apiIsRegisteredAsAService() {
        assertNotNull(api());
    }

    @Test
    void everyApiMethodRunsForKnownAndUnknownInputs() {
        PlayerMock player = join("ApiAll");
        ZonePracticeApi api = api();
        List<String> failures = new ArrayList<>();
        List<Method> methods = Arrays.stream(ZonePracticeApi.class.getMethods())
                .filter(m -> Modifier.isAbstract(m.getModifiers()))
                .sorted(Comparator.comparing(Method::toString))
                .toList();
        for (Method method : methods) {
            for (boolean known : new boolean[] {true, false}) {
                Class<?>[] types = method.getParameterTypes();
                Object[] enumValues = Arrays.stream(types)
                        .filter(Class::isEnum)
                        .findFirst()
                        .<Object[]>map(Class::getEnumConstants)
                        .orElse(new Object[] {null});
                for (Object enumValue : enumValues) {
                    Object[] args = new Object[types.length];
                    String unsupported = null;
                    for (int i = 0; i < types.length; i++) {
                        Class<?> type = types[i];
                        if (type == Player.class) args[i] = player;
                        else if (type == Plugin.class) args[i] = plugin;
                        else if (type == String.class)
                            args[i] = !known ? "Nope" : method.getName().contains("Division") ? "RECRUIT" : "ASword";
                        else if (type.isEnum())
                            args[i] = enumValue != null && type == enumValue.getClass()
                                    ? enumValue
                                    : type.getEnumConstants()[0];
                        else if (type == boolean.class) args[i] = false;
                        else if (type == int.class) args[i] = 1;
                        else unsupported = type.getName();
                    }
                    String label = method.getName() + Arrays.toString(args).replace(player.toString(), "player");
                    if (unsupported != null) {
                        failures.add(label + " -> unsupported parameter " + unsupported + " (extend this test)");
                        continue;
                    }
                    try {
                        method.invoke(api, args);
                        tick(1);
                    } catch (InvocationTargetException e) {
                        Throwable root = e.getCause();
                        while (root.getCause() != null) root = root.getCause();
                        String at = Arrays.stream(root.getStackTrace())
                                .filter(f -> f.getClassName().startsWith("dev.nandi0813"))
                                .findFirst()
                                .map(StackTraceElement::toString)
                                .orElse("?");
                        failures.add(label + " -> " + root + " at " + at);
                    } catch (IllegalAccessException e) {
                        failures.add(label + " -> " + e);
                    }
                }
            }
        }
        player.closeInventory();
        api.leaveAllQueues(player);
        quit(player);
        assertTrue(failures.isEmpty(), String.join("\n", failures));
    }

    @Test
    void leaseArenaReturnsNullForUnknownArena() {
        assertNull(ZonePracticeApi.getInstance().leaseArena(plugin, "missing"));
    }

    @Test
    void queueRoundTrip() {
        PlayerMock player = join("ApiQueue");
        ZonePracticeApi api = api();
        assertTrue(api.queuePlayer(player, "ASword", false, false));
        assertTrue(api.isQueued(player, "ASword"));
        assertEquals(List.of("ASword"), api.getQueuedLadderNames(player));
        assertEquals(1, api.getQueuePlayerCount("ASword", false));
        assertEquals(PlayerState.QUEUE, api.getPlayerState(player));
        api.leaveQueue(player, "ASword");
        assertFalse(api.isQueued(player, "ASword"));
        assertFalse(api.queuePlayer(player, "Nope", false, false));
        quit(player);
    }

    @Test
    void statsReadThroughTheApi() {
        PlayerMock player = join("ApiStats");
        Profile profile = ProfileManager.getInstance().getProfile(player);
        profile.getStats().setExperience(1234);
        profile.getStats().getLadderStat(ladder).setElo(1111);
        profile.getStats().getLadderStat(ladder).setUnRankedWins(3);
        ZonePracticeApi api = api();
        assertEquals(1234, api.getExperience(player));
        assertEquals(1111, api.getElo(player, "ASword"));
        assertEquals(3, api.getLadderWins(player, "ASword", WeightClass.UNRANKED));
        assertEquals(3, api.getGlobalWins(player));
        assertTrue(api.getLadderNames().contains("ASword"));
        assertTrue(api.getDivisionNames(DivisionName.SHORT).size() > 1);
        assertEquals(PlayerState.LOBBY, api.getPlayerState(player));
        quit(player);
    }

    @Test
    void startMatchStartsDuelBetweenLobbyPlayers() {
        PlayerMock a = join("ApiMatchA");
        PlayerMock b = join("ApiMatchB");
        ZonePracticeApi api = api();
        Match match = api.startMatch(a, b, "ASword", false, 0, null);
        assertNotNull(match);
        tickUntil(
                () -> api.getPlayerState(a) == PlayerState.MATCH && api.getPlayerState(b) == PlayerState.MATCH,
                200,
                "match started");
        assertEquals(match, api.getMatch(a));
        assertEquals(match, api.getMatch(b));
        quit(a);
        quit(b);
        tickUntil(() -> arena.getAvailableArena() != null, 400, "arena freed");
    }

    @Test
    void startMatchUsesNamedArenaAndRounds() {
        PlayerMock a = join("ApiMatchE");
        PlayerMock b = join("ApiMatchF");
        Match match = api().startMatch(a, b, "ASword", false, 3, "AArena");
        assertNotNull(match);
        assertEquals("AArena", match.getArenaName());
        assertEquals(3, match.getWinsNeeded());
        quit(a);
        quit(b);
        tickUntil(() -> arena.getAvailableArena() != null, 400, "arena freed");
    }

    @Test
    void startMatchRejects() {
        PlayerMock a = join("ApiMatchC");
        PlayerMock b = join("ApiMatchD");
        ZonePracticeApi api = api();
        assertNull(api.startMatch(a, a, "ASword", false, 0, null));
        assertNull(api.startMatch(a, b, "Nope", false, 0, null));
        assertNull(api.startMatch(a, b, "ASword", false, 0, "Nope"));
        assertNull(api.startMatch(a, b, "AUnrankedOnly", true, 0, null));
        ProfileManager.getInstance().getProfile(b).setStatus(ProfileStatus.QUEUE);
        assertNull(api.startMatch(a, b, "ASword", false, 0, null));
        ProfileManager.getInstance().getProfile(b).setStatus(ProfileStatus.LOBBY);
        assertNull(api.getMatch(a));
        assertNull(api.getMatch(b));
        quit(a);
        quit(b);
    }

    @Test
    void unrecordedMatchSavesNothing() {
        PlayerMock a = join("ApiMatchU1");
        PlayerMock b = join("ApiMatchU2");
        Match match = api().startMatch(a, b, "ASword", false, false, 1, null);
        assertNotNull(match);
        assertTrue(match.isUnrecorded());
        tickUntil(() -> isLive(match), 300, "match live");
        int winsBefore = ProfileManager.getInstance()
                .getProfile(a)
                .getStats()
                .getLadderStat(ladder)
                .getUnRankedWins();
        int lossesBefore = ProfileManager.getInstance()
                .getProfile(b)
                .getStats()
                .getLadderStat(ladder)
                .getUnRankedLosses();
        b.damage(1000, a);
        tickUntil(() -> !MatchManager.getInstance().getLiveMatches().contains(match), 400, "match end");
        assertEquals(
                winsBefore,
                ProfileManager.getInstance()
                        .getProfile(a)
                        .getStats()
                        .getLadderStat(ladder)
                        .getUnRankedWins());
        assertEquals(
                lossesBefore,
                ProfileManager.getInstance()
                        .getProfile(b)
                        .getStats()
                        .getLadderStat(ladder)
                        .getUnRankedLosses());
        assertTrue(MatchHistoryManager.getInstance()
                .getMatchHistory(a.getUniqueId())
                .load()
                .isEmpty());
        assertTrue(MatchHistoryManager.getInstance()
                .getMatchHistory(b.getUniqueId())
                .load()
                .isEmpty());
        quit(a);
        quit(b);
        tickUntil(() -> arena.getAvailableArena() != null, 400, "arena freed");
    }

    @Test
    void recordedMatchStillCountsWins() {
        PlayerMock a = join("ApiMatchR1");
        PlayerMock b = join("ApiMatchR2");
        Match match = api().startMatch(a, b, "ASword", false, true, 1, null);
        assertNotNull(match);
        assertFalse(match.isUnrecorded());
        tickUntil(() -> isLive(match), 300, "match live");
        int winsBefore = ProfileManager.getInstance()
                .getProfile(a)
                .getStats()
                .getLadderStat(ladder)
                .getUnRankedWins();
        b.damage(1000, a);
        tickUntil(() -> !MatchManager.getInstance().getLiveMatches().contains(match), 400, "match end");
        assertEquals(
                winsBefore + 1,
                ProfileManager.getInstance()
                        .getProfile(a)
                        .getStats()
                        .getLadderStat(ladder)
                        .getUnRankedWins());
        quit(a);
        quit(b);
        tickUntil(() -> arena.getAvailableArena() != null, 400, "arena freed");
    }

    @Test
    void unrecordedRankedIsRejected() {
        PlayerMock a = join("ApiMatchR3");
        PlayerMock b = join("ApiMatchR4");
        assertNull(api().startMatch(a, b, "ASword", true, false, 0, null));
        quit(a);
        quit(b);
    }

    private static boolean isLive(Match match) {
        return ((dev.nandi0813.practice.manager.fight.match.Match) match).getStatus() == MatchStatus.LIVE;
    }
}
