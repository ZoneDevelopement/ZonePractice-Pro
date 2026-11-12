package dev.nandi0813.practice.manager.arena.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.nandi0813.practice.manager.arena.util.ArenaChunkTickets.Priority;
import dev.nandi0813.practice.testkit.PluginTestBase;
import dev.nandi0813.practice.testkit.TestWorld;
import dev.nandi0813.practice.util.Cuboid;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import org.bukkit.Location;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

final class ArenaChunkTicketsTest extends PluginTestBase {

    @AfterEach
    void tearDown() {
        TestWorld world = (TestWorld) ArenaWorldUtil.getArenasWorld();
        world.setDeferAsyncLoads(false);
        world.completeAsyncLoads();
    }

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

    @Test
    void sameChunkLoadsOnce() {
        TestWorld world = (TestWorld) ArenaWorldUtil.getArenasWorld();
        world.setDeferAsyncLoads(true);
        int cx = 11_000;
        int cz = 10_000;

        CompletableFuture<Void> first = ArenaChunkTickets.acquire(world, cx, cz);
        CompletableFuture<Void> second = ArenaChunkTickets.acquire(world, cx, cz);
        assertSame(first, second, "the same chunk shares one load");
        assertEquals(1, world.getPendingLoads().size());

        world.completeAsyncLoads();
        assertTrue(first.isDone());
        assertTrue(world.hasPluginTicket(cx, cz), "ticket added once the chunk loads");

        ArenaChunkTickets.release(world, cx, cz);
        ArenaChunkTickets.release(world, cx, cz);
        assertFalse(world.hasPluginTicket(cx, cz), "ticket gone after both holders release");
    }

    @Test
    void loadsBeyondTheCapWait() {
        TestWorld world = (TestWorld) ArenaWorldUtil.getArenasWorld();
        world.setDeferAsyncLoads(true);
        List<CompletableFuture<Void>> futures = new ArrayList<>();
        int count = ArenaChunkTickets.MAX_IN_FLIGHT + 6;
        for (int i = 0; i < count; i++) futures.add(ArenaChunkTickets.acquire(world, 12_000 + i, 10_000));

        assertEquals(ArenaChunkTickets.MAX_IN_FLIGHT, world.getPendingLoads().size());
        assertEquals(6, ArenaChunkTickets.queued());

        world.completeAsyncLoads();
        for (CompletableFuture<Void> future : futures) assertTrue(future.isDone());
        assertEquals(0, ArenaChunkTickets.inFlight());
        assertEquals(0, ArenaChunkTickets.queued());
        for (int i = 0; i < count; i++) assertTrue(world.hasPluginTicket(12_000 + i, 10_000));

        for (int i = 0; i < count; i++) ArenaChunkTickets.release(world, 12_000 + i, 10_000);
    }

    @Test
    void urgentLoadsGoFirst() {
        TestWorld world = (TestWorld) ArenaWorldUtil.getArenasWorld();
        world.setDeferAsyncLoads(true);
        for (int i = 0; i < ArenaChunkTickets.MAX_IN_FLIGHT; i++)
            ArenaChunkTickets.acquire(world, 13_000 + i, 10_000, Priority.START);
        ArenaChunkTickets.acquire(world, 13_100, 10_000, Priority.PREFETCH);
        ArenaChunkTickets.acquire(world, 13_200, 10_000, Priority.ACTIVE);

        world.completeNextAsyncLoad();
        List<TestWorld.PendingLoad> pending = world.getPendingLoads();
        assertEquals(13_200, pending.get(pending.size() - 1).x(), "the active load starts before the prefetch");

        world.completeAsyncLoads();
        for (int i = 0; i < ArenaChunkTickets.MAX_IN_FLIGHT; i++) ArenaChunkTickets.release(world, 13_000 + i, 10_000);
        ArenaChunkTickets.release(world, 13_100, 10_000);
        ArenaChunkTickets.release(world, 13_200, 10_000);
    }

    @Test
    void releaseBeforeLoadLeavesNoTicket() {
        TestWorld world = (TestWorld) ArenaWorldUtil.getArenasWorld();
        world.setDeferAsyncLoads(true);

        ArenaChunkTickets.acquire(world, 14_000, 10_000);
        ArenaChunkTickets.release(world, 14_000, 10_000);
        world.completeAsyncLoads();
        assertFalse(world.hasPluginTicket(14_000, 10_000), "a load released before it finishes adds no ticket");
    }

    @Test
    void leaseAroundTicketsThreeByThree() {
        TestWorld world = (TestWorld) ArenaWorldUtil.getArenasWorld();
        ChunkLease lease = ChunkLease.around(List.of(new Location(world, 15_000 * 16 + 8, 64, 8)), 1, Priority.START);

        assertEquals(9, lease.size());
        for (int cx = 14_999; cx <= 15_001; cx++)
            for (int cz = -1; cz <= 1; cz++) assertTrue(world.hasPluginTicket(cx, cz), "chunk " + cx + "," + cz);
        assertTrue(lease.isLoaded());

        lease.release();
        lease.release();
        for (int cx = 14_999; cx <= 15_001; cx++)
            for (int cz = -1; cz <= 1; cz++) assertFalse(world.hasPluginTicket(cx, cz));
    }

    @Test
    void abandonedQueuedLoadIsDropped() {
        TestWorld world = (TestWorld) ArenaWorldUtil.getArenasWorld();
        world.setDeferAsyncLoads(true);
        for (int i = 0; i < ArenaChunkTickets.MAX_IN_FLIGHT; i++) ArenaChunkTickets.acquire(world, 16_000 + i, 10_000);

        ArenaChunkTickets.acquire(world, 16_100, 10_000);
        assertEquals(1, ArenaChunkTickets.queued());

        ArenaChunkTickets.release(world, 16_100, 10_000);
        assertEquals(0, ArenaChunkTickets.queued(), "a queued load nobody holds is dropped");

        while (!world.getPendingLoads().isEmpty()) {
            world.completeNextAsyncLoad();
            assertTrue(world.getPendingLoads().stream().noneMatch(load -> load.x() == 16_100), "never requested");
        }
        assertFalse(world.hasPluginTicket(16_100, 10_000));

        for (int i = 0; i < ArenaChunkTickets.MAX_IN_FLIGHT; i++) ArenaChunkTickets.release(world, 16_000 + i, 10_000);
    }

    @Test
    void leaseReleaseCancelsBorderLoads() {
        TestWorld world = (TestWorld) ArenaWorldUtil.getArenasWorld();
        world.setDeferAsyncLoads(true);
        for (int i = 0; i < ArenaChunkTickets.MAX_IN_FLIGHT; i++) ArenaChunkTickets.acquire(world, 17_000 + i, 10_000);

        Cuboid cuboid = new Cuboid(world, 17_500 * 16, 64, 10_000 * 16, 17_500 * 16 + 15, 80, 10_000 * 16 + 15);
        ChunkLease lease = ChunkLease.cuboid(cuboid, Priority.START);
        assertTrue(ArenaChunkTickets.queued() > 0, "the cuboid and its border queue behind the cap");

        lease.release();
        assertEquals(0, ArenaChunkTickets.queued(), "border loads nobody wants are dropped");

        world.completeAsyncLoads();
        for (int i = 0; i < ArenaChunkTickets.MAX_IN_FLIGHT; i++) ArenaChunkTickets.release(world, 17_000 + i, 10_000);
    }
}
