package dev.nandi0813.practice.manager.arena.arenas;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.nandi0813.practice.manager.arena.util.ArenaWorldUtil;
import dev.nandi0813.practice.testkit.Fixtures;
import dev.nandi0813.practice.testkit.PluginTestBase;
import dev.nandi0813.practice.testkit.TestWorld;
import org.bukkit.Location;
import org.junit.jupiter.api.Test;

final class ArenaSpawnChunksTest extends PluginTestBase {

    @Test
    void enabledArenaKeepsOnlyItsSpawnChunksLoaded() {
        TestWorld world = (TestWorld) ArenaWorldUtil.getArenasWorld();
        Arena arena = Fixtures.arena("SpawnChunkArena");
        Location position1 = arena.getPosition1();
        Location position2 = arena.getPosition2();
        int cornerX = arena.getCuboid().getLowerX() >> 4;
        int cornerZ = arena.getCuboid().getLowerZ() >> 4;

        assertTrue(world.hasPluginTicket(position1.getBlockX() >> 4, position1.getBlockZ() >> 4), "spawn 1 kept");
        assertTrue(world.hasPluginTicket(position2.getBlockX() >> 4, position2.getBlockZ() >> 4), "spawn 2 kept");
        assertFalse(world.hasPluginTicket(cornerX, cornerZ), "untouched corner chunk not kept");

        arena.setEnabled(false);
        assertFalse(
                world.hasPluginTicket(position1.getBlockX() >> 4, position1.getBlockZ() >> 4),
                "spawn 1 released when disabled");
        assertFalse(
                world.hasPluginTicket(position2.getBlockX() >> 4, position2.getBlockZ() >> 4),
                "spawn 2 released when disabled");
    }
}
