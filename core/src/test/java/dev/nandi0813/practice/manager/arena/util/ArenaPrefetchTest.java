package dev.nandi0813.practice.manager.arena.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.nandi0813.practice.manager.arena.arenas.Arena;
import dev.nandi0813.practice.manager.ladder.abstraction.normal.NormalLadder;
import dev.nandi0813.practice.manager.ladder.enums.LadderType;
import dev.nandi0813.practice.manager.ladder.enums.WeightClassType;
import dev.nandi0813.practice.testkit.Fixtures;
import dev.nandi0813.practice.testkit.PluginTestBase;
import dev.nandi0813.practice.testkit.TestWorld;
import java.util.ArrayList;
import java.util.List;
import org.bukkit.Location;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

final class ArenaPrefetchTest extends PluginTestBase {

    @AfterEach
    void tearDown() {
        ArenaPrefetch.clear();
    }

    private static void unloadSpawns(Arena arena) {
        for (Location spawn : arena.getStandingLocations())
            spawn.getWorld().unloadChunk(spawn.getBlockX() >> 4, spawn.getBlockZ() >> 4, false);
    }

    private static boolean hasTicket(Location location) {
        TestWorld world = (TestWorld) ArenaWorldUtil.getArenasWorld();
        return world.hasPluginTicket(location.getBlockX() >> 4, location.getBlockZ() >> 4);
    }

    @Test
    void prefetchLoadsTheSpawnChunksUntilExpiry() {
        NormalLadder ladder = Fixtures.ladder("PfOne", LadderType.BASIC, WeightClassType.UNRANKED);
        Arena arena = Fixtures.arena("PfArenaOne", ladder);
        unloadSpawns(arena);

        ArenaPrefetch.prefetch(ladder);
        assertEquals(1, ArenaPrefetch.held());
        assertTrue(hasTicket(arena.getPosition1()), "spawn chunk held while prefetched");

        tick(ArenaPrefetch.EXPIRY_TICKS + 2);
        assertEquals(0, ArenaPrefetch.held());
        assertFalse(hasTicket(arena.getPosition1()), "spawn chunk released after expiry");
    }

    @Test
    void refreshedEntryStillExpires() {
        NormalLadder ladder = Fixtures.ladder("PfRefresh", LadderType.BASIC, WeightClassType.UNRANKED);
        Arena arena = Fixtures.arena("PfRefreshArena", ladder);
        unloadSpawns(arena);

        ArenaPrefetch.prefetch(ladder);
        tick(300);
        ArenaPrefetch.prefetch(ladder);
        tick(ArenaPrefetch.EXPIRY_TICKS + 2);
        assertEquals(0, ArenaPrefetch.held());
        assertFalse(hasTicket(arena.getPosition1()), "spawn chunk released after the refreshed expiry");
    }

    @Test
    void prefetchKeepsAtMostTwoArenas() {
        List<Arena> arenas = new ArrayList<>();
        for (int i = 1; i <= 3; i++) {
            NormalLadder ladder = Fixtures.ladder("PfCap" + i, LadderType.BASIC, WeightClassType.UNRANKED);
            Arena arena = Fixtures.arena("PfCapArena" + i, ladder);
            unloadSpawns(arena);
            arenas.add(arena);
            ArenaPrefetch.prefetch(ladder);
        }

        assertEquals(ArenaPrefetch.MAX_ARENAS, ArenaPrefetch.held());
        assertFalse(hasTicket(arenas.get(0).getPosition1()), "the oldest prefetch is released for the newest");
        assertTrue(hasTicket(arenas.get(2).getPosition1()), "the newest prefetch is held");
    }
}
