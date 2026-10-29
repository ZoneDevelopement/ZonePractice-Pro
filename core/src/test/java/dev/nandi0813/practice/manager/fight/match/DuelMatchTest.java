package dev.nandi0813.practice.manager.fight.match;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.nandi0813.practice.manager.arena.arenas.Arena;
import dev.nandi0813.practice.manager.fight.match.enums.MatchStatus;
import dev.nandi0813.practice.manager.fight.match.util.MatchPreparation;
import dev.nandi0813.practice.manager.ladder.abstraction.normal.NormalLadder;
import dev.nandi0813.practice.manager.ladder.enums.LadderType;
import dev.nandi0813.practice.manager.ladder.enums.WeightClassType;
import dev.nandi0813.practice.manager.profile.ProfileManager;
import dev.nandi0813.practice.manager.profile.enums.ProfileStatus;
import dev.nandi0813.practice.manager.queue.QueueManager;
import dev.nandi0813.practice.testkit.Fixtures;
import dev.nandi0813.practice.testkit.PluginTestBase;
import dev.nandi0813.practice.testkit.TestWorld;
import java.util.Arrays;
import org.bukkit.Material;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

final class DuelMatchTest extends PluginTestBase {

    static NormalLadder ladder;
    static Arena arena;

    @BeforeAll
    static void setUpLadderAndArena() {
        ladder = Fixtures.ladder("DSword", LadderType.BASIC, WeightClassType.UNRANKED);
        arena = Fixtures.arena("DArena", ladder);
    }

    private static Match startDuel(PlayerMock a, PlayerMock b) {
        QueueManager.getInstance().createUnrankedQueue(a, ladder);
        QueueManager.getInstance().createUnrankedQueue(b, ladder);
        tickUntil(
                () -> MatchManager.getInstance().getPlayerMatches().containsKey(a)
                        && MatchManager.getInstance().getPlayerMatches().containsKey(b),
                200,
                "match start");
        return MatchManager.getInstance().getPlayerMatches().get(a);
    }

    @Test
    void matchStartsInTheArenaAndGoesLive() {
        PlayerMock a = join("DuelA1");
        PlayerMock b = join("DuelB1");
        Match m = startDuel(a, b);
        assertTrue(arena.getCuboid().contains(a.getLocation()), "teleported into arena");
        tickUntil(() -> m.getStatus() == MatchStatus.LIVE, 300, "match live");
        assertTrue(
                Arrays.stream(a.getInventory().getContents())
                        .anyMatch(i -> i != null && i.getType() == Material.DIAMOND_SWORD),
                "kit given");
        b.damage(1000, a);
        tickUntil(() -> !MatchManager.getInstance().getLiveMatches().contains(m), 400, "match end");
        quit(a);
        quit(b);
    }

    @Test
    void killEndsTheMatchAndRecordsStats() {
        PlayerMock a = join("DuelA2");
        PlayerMock b = join("DuelB2");
        Match m = startDuel(a, b);
        tickUntil(() -> m.getStatus() == MatchStatus.LIVE, 300, "match live");
        b.damage(1000, a);
        tickUntil(() -> !MatchManager.getInstance().getLiveMatches().contains(m), 400, "match end");
        assertEquals(
                ProfileStatus.LOBBY, ProfileManager.getInstance().getProfile(a).getStatus());
        assertEquals(
                ProfileStatus.LOBBY, ProfileManager.getInstance().getProfile(b).getStatus());
        assertEquals(
                1,
                ProfileManager.getInstance()
                        .getProfile(a)
                        .getStats()
                        .getLadderStat(ladder)
                        .getUnRankedWins());
        assertEquals(
                1,
                ProfileManager.getInstance()
                        .getProfile(b)
                        .getStats()
                        .getLadderStat(ladder)
                        .getUnRankedLosses());
        assertFalse(MatchManager.getInstance().getPlayerMatches().containsKey(a));
        assertFalse(MatchManager.getInstance().getPlayerMatches().containsKey(b));
        assertFalse(MatchManager.getInstance().getLiveMatches().contains(m));
        quit(a);
        quit(b);
    }

    @Test
    void quitMidMatchGivesTheOpponentTheWin() {
        PlayerMock a = join("DuelA3");
        PlayerMock b = join("DuelB3");
        Match m = startDuel(a, b);
        tickUntil(() -> m.getStatus() == MatchStatus.LIVE, 300, "match live");
        quit(b);
        tickUntil(() -> !MatchManager.getInstance().getLiveMatches().contains(m), 400, "match end");
        assertEquals(
                ProfileStatus.LOBBY, ProfileManager.getInstance().getProfile(a).getStatus());
        assertEquals(
                1,
                ProfileManager.getInstance()
                        .getProfile(a)
                        .getStats()
                        .getLadderStat(ladder)
                        .getUnRankedWins());
        assertFalse(MatchManager.getInstance().getPlayerMatches().containsKey(a));
        assertFalse(MatchManager.getInstance().getPlayerMatches().containsKey(b));
        quit(a);
    }

    private static TestWorld holdArenaChunks() {
        TestWorld world = (TestWorld) arena.getCuboid().getWorld();
        world.unloadChunk(
                arena.getPosition1().getBlockX() >> 4, arena.getPosition1().getBlockZ() >> 4, false);
        world.setDeferAsyncLoads(true);
        return world;
    }

    @Test
    void matchWaitsForItsArenaChunks() {
        TestWorld world = holdArenaChunks();
        try {
            PlayerMock a = join("DuelA4");
            PlayerMock b = join("DuelB4");
            QueueManager.getInstance().createUnrankedQueue(a, ladder);
            QueueManager.getInstance().createUnrankedQueue(b, ladder);
            tickUntil(() -> MatchPreparation.waiting() == 1, 200, "match waits for arena chunks");
            assertFalse(MatchManager.getInstance().getPlayerMatches().containsKey(a), "match not started yet");
            assertFalse(arena.getCuboid().contains(a.getLocation()), "not teleported before chunks load");

            world.completeAsyncLoads();
            tickUntil(() -> MatchManager.getInstance().getPlayerMatches().containsKey(a), 200, "match start");
            Match m = MatchManager.getInstance().getPlayerMatches().get(a);
            assertTrue(arena.getCuboid().contains(a.getLocation()), "teleported into arena");
            tickUntil(() -> m.getStatus() == MatchStatus.LIVE, 300, "match live");
            b.damage(1000, a);
            tickUntil(() -> !MatchManager.getInstance().getLiveMatches().contains(m), 400, "match end");
            quit(a);
            quit(b);
        } finally {
            world.setDeferAsyncLoads(false);
            world.completeAsyncLoads();
        }
    }

    @Test
    void arenaThatNeverLoadsCancelsTheStart() {
        TestWorld world = holdArenaChunks();
        try {
            PlayerMock a = join("DuelA5");
            PlayerMock b = join("DuelB5");
            QueueManager.getInstance().createUnrankedQueue(a, ladder);
            QueueManager.getInstance().createUnrankedQueue(b, ladder);
            tickUntil(() -> MatchPreparation.waiting() == 1, 200, "match waits for arena chunks");
            tick(205);
            assertFalse(MatchManager.getInstance().getPlayerMatches().containsKey(a), "start cancelled for a");
            assertFalse(MatchManager.getInstance().getPlayerMatches().containsKey(b), "start cancelled for b");
            assertEquals(
                    ProfileStatus.LOBBY,
                    ProfileManager.getInstance().getProfile(a).getStatus());
            assertEquals(
                    ProfileStatus.LOBBY,
                    ProfileManager.getInstance().getProfile(b).getStatus());
            assertTrue(arena.isAvailable(), "arena is free again");
            quit(a);
            quit(b);
        } finally {
            world.setDeferAsyncLoads(false);
            world.completeAsyncLoads();
        }
    }
}
