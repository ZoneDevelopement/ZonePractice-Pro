package dev.nandi0813.practice.manager.arena.arenas;

import static org.junit.jupiter.api.Assertions.assertFalse;

import dev.nandi0813.practice.manager.arena.arenas.interfaces.BasicArena;
import dev.nandi0813.practice.manager.arena.util.ArenaWorldUtil;
import dev.nandi0813.practice.testkit.Fixtures;
import dev.nandi0813.practice.testkit.PluginTestBase;
import dev.nandi0813.practice.testkit.TestWorld;
import java.util.ArrayList;
import java.util.List;
import org.bukkit.Location;
import org.junit.jupiter.api.Test;

final class ArenaSpawnChunksTest extends PluginTestBase {

    @Test
    void enabledArenaAndCopiesHoldNoChunkTickets() {
        TestWorld world = (TestWorld) ArenaWorldUtil.getArenasWorld();
        Arena arena = Fixtures.buildArena("IdleChunkArena", 2);
        arena.setEnabled(false);
        arena.setEnabled(true);
        List<BasicArena> all = new ArrayList<>(arena.getCopies());
        all.add(arena);
        for (BasicArena basic : all) {
            for (Location spawn : List.of(basic.getPosition1(), basic.getPosition2(), basic.getSpectatorLocation())) {
                assertFalse(
                        world.hasPluginTicket(spawn.getBlockX() >> 4, spawn.getBlockZ() >> 4),
                        basic.getName() + " keeps no ticket on " + spawn);
            }
        }
    }
}
