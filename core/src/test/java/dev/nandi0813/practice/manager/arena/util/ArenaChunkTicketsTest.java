package dev.nandi0813.practice.manager.arena.util;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.nandi0813.practice.testkit.PluginTestBase;
import dev.nandi0813.practice.testkit.TestWorld;
import org.junit.jupiter.api.Test;

final class ArenaChunkTicketsTest extends PluginTestBase {

    @Test
    void sharedChunkTicketStaysUntilTheLastRelease() {
        TestWorld world = (TestWorld) ArenaWorldUtil.getArenasWorld();
        int cx = 300;
        int cz = 300;

        ArenaChunkTickets.acquire(world, cx, cz).join();
        ArenaChunkTickets.acquire(world, cx, cz).join();
        assertTrue(world.hasPluginTicket(cx, cz), "ticket added on first acquire");

        ArenaChunkTickets.release(world, cx, cz);
        assertTrue(world.hasPluginTicket(cx, cz), "ticket kept while one holder remains");

        ArenaChunkTickets.release(world, cx, cz);
        assertFalse(world.hasPluginTicket(cx, cz), "ticket removed after the last release");
    }
}
