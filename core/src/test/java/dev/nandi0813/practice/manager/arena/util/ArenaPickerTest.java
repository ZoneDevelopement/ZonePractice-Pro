package dev.nandi0813.practice.manager.arena.util;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.nandi0813.practice.manager.arena.arenas.Arena;
import dev.nandi0813.practice.testkit.Fixtures;
import dev.nandi0813.practice.testkit.PluginTestBase;
import java.util.List;
import java.util.Random;
import org.bukkit.Location;
import org.junit.jupiter.api.Test;

final class ArenaPickerTest extends PluginTestBase {

    private static Random roll(double next, int index) {
        return new Random() {
            @Override
            public double nextDouble() {
                return next;
            }

            @Override
            public int nextInt(int bound) {
                return index;
            }
        };
    }

    private static void unloadSpawns(Arena arena) {
        for (Location spawn : arena.getStandingLocations())
            spawn.getWorld().unloadChunk(spawn.getBlockX() >> 4, spawn.getBlockZ() >> 4, false);
    }

    @Test
    void warmArenaIsPickedOnlyWhenTheRollAllowsIt() {
        Arena cold = Fixtures.arena("PickCold");
        Arena warm = Fixtures.arena("PickWarm");
        unloadSpawns(cold);
        for (Location spawn : warm.getStandingLocations())
            spawn.getWorld().getChunkAt(spawn.getBlockX() >> 4, spawn.getBlockZ() >> 4);
        assertFalse(ArenaPicker.spawnsLoaded(cold));
        assertTrue(ArenaPicker.spawnsLoaded(warm));

        assertSame(warm, ArenaPicker.pick(null, List.of(cold, warm), roll(0.0, 0)));
        assertSame(cold, ArenaPicker.pick(null, List.of(cold, warm), roll(0.99, 0)));
    }
}
