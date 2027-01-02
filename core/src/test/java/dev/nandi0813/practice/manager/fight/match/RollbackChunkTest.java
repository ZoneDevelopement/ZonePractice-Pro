package dev.nandi0813.practice.manager.fight.match;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.nandi0813.practice.manager.arena.arenas.Arena;
import dev.nandi0813.practice.manager.arena.arenas.interfaces.NormalArena;
import dev.nandi0813.practice.manager.fight.listener.BuildListener;
import dev.nandi0813.practice.manager.fight.match.enums.MatchStatus;
import dev.nandi0813.practice.manager.fight.util.ChangedBlock;
import dev.nandi0813.practice.manager.ladder.abstraction.normal.NormalLadder;
import dev.nandi0813.practice.manager.ladder.enums.LadderType;
import dev.nandi0813.practice.manager.ladder.enums.WeightClassType;
import dev.nandi0813.practice.manager.queue.QueueManager;
import dev.nandi0813.practice.testkit.Blocks;
import dev.nandi0813.practice.testkit.Fixtures;
import dev.nandi0813.practice.testkit.PluginTestBase;
import dev.nandi0813.practice.testkit.TestWorld;
import dev.nandi0813.practice.util.fightmapchange.FightChangeOptimized;
import dev.nandi0813.practice.util.fightmapchange.RollbackScheduler;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Item;
import org.bukkit.entity.minecart.ExplosiveMinecart;
import org.bukkit.event.entity.EntityPlaceEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

final class RollbackChunkTest extends PluginTestBase {

    static NormalLadder build;
    static Arena arena;
    // A quarantined arena stays unavailable for good, so the quarantine test gets its own ladder and arena.
    static NormalLadder quarantineLadder;
    static Arena quarantineArena;
    // Each new test gets its own ladder and arena for the same reason.
    static NormalLadder fireLadder;
    static Arena fireArena;
    static NormalLadder callbackLadder;
    static Arena callbackArena;
    static NormalLadder resetLadder;
    static Arena resetArena;
    static NormalLadder retryLadder;
    static Arena retryArena;
    static NormalLadder budgetLadder;
    static Arena budgetArena;
    static NormalLadder staleLadder;
    static Arena staleArena;
    static NormalLadder changeLadder;
    static Arena changeArena;
    static NormalLadder entityLadder;
    static Arena entityArena;
    static NormalLadder replaceLadder;
    static Arena replaceArena;
    static NormalLadder lateFireLadder;
    static Arena lateFireArena;
    static NormalLadder vehicleLadder;
    static Arena vehicleArena;
    static NormalLadder sharedBasicLadder;
    static Arena sharedBasicArena;
    static NormalLadder boundaryLadder;
    static Arena boundaryArena;

    @BeforeAll
    static void setUpLaddersAndArenas() {
        build = Fixtures.ladder("RBuild", LadderType.BUILD, WeightClassType.UNRANKED);
        arena = Fixtures.buildArena("RArena", build);
        quarantineLadder = Fixtures.ladder("RBuildQ", LadderType.BUILD, WeightClassType.UNRANKED);
        quarantineArena = Fixtures.buildArena("RArenaQ", quarantineLadder);
        fireLadder = Fixtures.ladder("RBuildF", LadderType.BUILD, WeightClassType.UNRANKED);
        fireArena = Fixtures.buildArena("RArenaF", fireLadder);
        callbackLadder = Fixtures.ladder("RBuildC", LadderType.BUILD, WeightClassType.UNRANKED);
        callbackArena = Fixtures.buildArena("RArenaC", callbackLadder);
        resetLadder = Fixtures.ladder("RBuildR", LadderType.BUILD, WeightClassType.UNRANKED);
        resetArena = Fixtures.buildArena("RArenaR", resetLadder);
        retryLadder = Fixtures.ladder("RBuildT", LadderType.BUILD, WeightClassType.UNRANKED);
        retryArena = Fixtures.buildArena("RArenaT", retryLadder);
        budgetLadder = Fixtures.ladder("RBuildB", LadderType.BUILD, WeightClassType.UNRANKED);
        budgetArena = Fixtures.buildArena("RArenaB", budgetLadder);
        staleLadder = Fixtures.ladder("RBuildS", LadderType.BUILD, WeightClassType.UNRANKED);
        staleArena = Fixtures.buildArena("RArenaS", staleLadder);
        changeLadder = Fixtures.ladder("RBuildH", LadderType.BUILD, WeightClassType.UNRANKED);
        changeArena = Fixtures.buildArena("RArenaH", changeLadder);
        entityLadder = Fixtures.ladder("RBuildE", LadderType.BUILD, WeightClassType.UNRANKED);
        entityArena = Fixtures.buildArena("RArenaE", entityLadder);
        replaceLadder = Fixtures.ladder("RBuildP", LadderType.BUILD, WeightClassType.UNRANKED);
        replaceArena = Fixtures.buildArena("RArenaP", replaceLadder);
        lateFireLadder = Fixtures.ladder("RBuildL", LadderType.BUILD, WeightClassType.UNRANKED);
        lateFireArena = Fixtures.buildArena("RArenaL", lateFireLadder);
        vehicleLadder = Fixtures.ladder("RBuildV", LadderType.BUILD, WeightClassType.UNRANKED);
        vehicleArena = Fixtures.buildArena("RArenaV", vehicleLadder);
        sharedBasicLadder = Fixtures.ladder("RBasicShared", LadderType.BASIC, WeightClassType.UNRANKED);
        sharedBasicArena = Fixtures.arena("RBasicSharedArena", sharedBasicLadder);
        boundaryLadder = Fixtures.ladder("RBuildBounds", LadderType.BUILD, WeightClassType.UNRANKED);
        boundaryArena = Fixtures.buildArena("RArenaBounds", boundaryLadder);
    }

    private static Match startMatch(NormalLadder ladder, PlayerMock a, PlayerMock b) {
        QueueManager.getInstance().createUnrankedQueue(a, ladder);
        QueueManager.getInstance().createUnrankedQueue(b, ladder);
        tickUntil(
                () -> MatchManager.getInstance().getPlayerMatches().containsKey(a)
                        && MatchManager.getInstance().getPlayerMatches().containsKey(b),
                200,
                "match start");
        Match m = MatchManager.getInstance().getPlayerMatches().get(a);
        tickUntil(() -> m.getStatus() == MatchStatus.LIVE, 300, "match live");
        return m;
    }

    private static Location at(NormalArena origin, int dx, int dy, int dz) {
        return origin.getPosition1().clone().add(dx, dy, dz);
    }

    // The block sits in a chunk no spawn is in, so unloading it leaves the players' chunks alone.
    private static Location farBlock(Arena origin) {
        Location block = at(origin, 18, 1, 18);
        assertFalse(
                sameChunk(block, origin.getPosition1()) || sameChunk(block, origin.getPosition2()),
                "block chunk holds no spawn");
        return block;
    }

    private static boolean sameChunk(Location a, Location b) {
        return a.getBlockX() >> 4 == b.getBlockX() >> 4 && a.getBlockZ() >> 4 == b.getBlockZ() >> 4;
    }

    private static boolean loadPending(TestWorld world, int cx, int cz) {
        return world.getPendingLoads().stream().anyMatch(load -> load.x() == cx && load.z() == cz);
    }

    @Test
    void rollbackWaitsForAnUnloadedChunk() {
        PlayerMock a = join("RollA1");
        PlayerMock b = join("RollB1");
        Match m = startMatch(build, a, b);
        Location block = farBlock(arena);
        assertFalse(Blocks.place(a, Material.STONE, block).isCancelled(), "placement allowed");
        TestWorld world = (TestWorld) arena.getCuboid().getWorld();
        int cx = block.getBlockX() >> 4;
        int cz = block.getBlockZ() >> 4;
        world.setDeferAsyncLoads(true);
        try {
            b.damage(1000, a);
            tick(1);
            world.unloadChunk(cx, cz, false);
            tick(40);
            assertFalse(world.isChunkLoaded(cx, cz), "rollback does not load the chunk synchronously");
            assertFalse(arena.isAvailable(), "arena stays busy until the chunk loads");

            tickUntil(() -> !world.getPendingLoads().isEmpty(), 300, "rollback requests the chunk");
            world.completeAsyncLoads();
            tickUntil(() -> arena.isAvailable(), 600, "arena available after rollback");
            assertEquals(Material.AIR, block.getBlock().getType(), "placed block rolled back");
        } finally {
            world.setDeferAsyncLoads(false);
            world.completeAsyncLoads();
        }
        quit(a);
        quit(b);
    }

    @Test
    void failedRollbackQuarantinesTheArena() {
        PlayerMock a = join("RollA2");
        PlayerMock b = join("RollB2");
        Match m = startMatch(quarantineLadder, a, b);
        Location block = farBlock(quarantineArena);
        assertFalse(Blocks.place(a, Material.STONE, block).isCancelled(), "placement allowed");
        TestWorld world = (TestWorld) quarantineArena.getCuboid().getWorld();
        int cx = block.getBlockX() >> 4;
        int cz = block.getBlockZ() >> 4;
        world.setDeferAsyncLoads(true);
        try {
            b.damage(1000, a);
            tick(1);
            world.unloadChunk(cx, cz, false);
            tick(600 + 100 + 600 + 200);
            assertFalse(quarantineArena.isAvailable(), "arena quarantined after a failed rollback");
            assertFalse(MatchManager.getInstance().getLiveMatches().contains(m), "match no longer live");
        } finally {
            world.setDeferAsyncLoads(false);
            world.completeAsyncLoads();
        }
        quit(a);
        quit(b);
    }

    @Test
    void fireOnlyCleanupWaitsForItsChunk() {
        PlayerMock a = join("RollA3");
        PlayerMock b = join("RollB3");
        Match m = startMatch(fireLadder, a, b);
        Block fire = farBlock(fireArena).getBlock();
        fire.setType(Material.FIRE);
        m.getFightChange().trackFirePosition(fire);
        TestWorld world = (TestWorld) fireArena.getCuboid().getWorld();
        int cx = fire.getX() >> 4;
        int cz = fire.getZ() >> 4;
        world.setDeferAsyncLoads(true);
        try {
            b.damage(1000, a);
            tick(1);
            world.unloadChunk(cx, cz, false);
            tickUntil(() -> loadPending(world, cx, cz), 300, "cleanup requests the fire chunk");
            tick(40);
            assertFalse(fireArena.isAvailable(), "arena stays busy until the fire chunk loads");

            world.completeAsyncLoads();
            tickUntil(() -> fireArena.isAvailable(), 600, "arena available after rollback");
            assertEquals(Material.AIR, fire.getType(), "fire extinguished");
        } finally {
            world.setDeferAsyncLoads(false);
            world.completeAsyncLoads();
        }
        quit(a);
        quit(b);
    }

    @Test
    void failureSkipsTheSuccessCallback() {
        PlayerMock a = join("RollA4");
        PlayerMock b = join("RollB4");
        Match m = startMatch(callbackLadder, a, b);
        Location block = farBlock(callbackArena);
        assertFalse(Blocks.place(a, Material.STONE, block).isCancelled(), "placement allowed");
        TestWorld world = (TestWorld) callbackArena.getCuboid().getWorld();
        int cx = block.getBlockX() >> 4;
        int cz = block.getBlockZ() >> 4;
        AtomicBoolean completed = new AtomicBoolean();
        AtomicBoolean failed = new AtomicBoolean();
        world.setDeferAsyncLoads(true);
        try {
            world.unloadChunk(cx, cz, false);
            m.getFightChange().rollback(300, 100, () -> completed.set(true), () -> failed.set(true));
            tick(600 + 100 + 600 + 200);
            assertTrue(failed.get(), "failure callback ran");
            assertFalse(completed.get(), "success callback skipped");
        } finally {
            world.setDeferAsyncLoads(false);
            world.completeAsyncLoads();
        }
        b.damage(1000, a);
        tickUntil(() -> !MatchManager.getInstance().getLiveMatches().contains(m), 600, "match no longer live");
        quit(a);
        quit(b);
    }

    @Test
    void failedResetBetweenRoundsEndsTheMatch() {
        PlayerMock a = join("RollA5");
        PlayerMock b = join("RollB5");
        Match m = startMatch(resetLadder, a, b);
        Location block = farBlock(resetArena);
        assertFalse(Blocks.place(a, Material.STONE, block).isCancelled(), "placement allowed");
        TestWorld world = (TestWorld) resetArena.getCuboid().getWorld();
        int cx = block.getBlockX() >> 4;
        int cz = block.getBlockZ() >> 4;
        AtomicBoolean nextRound = new AtomicBoolean();
        world.setDeferAsyncLoads(true);
        try {
            world.unloadChunk(cx, cz, false);
            m.resetMap(() -> nextRound.set(true));
            tick(600 + 100 + 600 + 200);
            assertFalse(nextRound.get(), "next round not started after a failed reset");
            assertFalse(MatchManager.getInstance().getLiveMatches().contains(m), "match no longer live");
            assertFalse(resetArena.isAvailable(), "arena quarantined after a failed reset");
        } finally {
            world.setDeferAsyncLoads(false);
            world.completeAsyncLoads();
        }
        quit(a);
        quit(b);
    }

    @Test
    void failedLoadIsRetried() {
        PlayerMock a = join("RollA6");
        PlayerMock b = join("RollB6");
        Match m = startMatch(retryLadder, a, b);
        Location block = farBlock(retryArena);
        assertFalse(Blocks.place(a, Material.STONE, block).isCancelled(), "placement allowed");
        TestWorld world = (TestWorld) retryArena.getCuboid().getWorld();
        int cx = block.getBlockX() >> 4;
        int cz = block.getBlockZ() >> 4;
        world.setDeferAsyncLoads(true);
        try {
            b.damage(1000, a);
            tick(1);
            world.unloadChunk(cx, cz, false);
            tickUntil(() -> loadPending(world, cx, cz), 300, "rollback requests the chunk");
            world.failNextAsyncLoad();
            tickUntil(() -> loadPending(world, cx, cz), 300, "failed load is requested again");
            world.completeAsyncLoads();
            tickUntil(() -> retryArena.isAvailable(), 600, "arena available after retry");
            assertEquals(Material.AIR, block.getBlock().getType(), "placed block rolled back");
        } finally {
            world.setDeferAsyncLoads(false);
            world.completeAsyncLoads();
        }
        quit(a);
        quit(b);
    }

    @Test
    void rollbackStaysInsideTheTickBudget() {
        PlayerMock a = join("RollA7");
        PlayerMock b = join("RollB7");
        Match m = startMatch(budgetLadder, a, b);
        List<Block> placed = new ArrayList<>();
        for (int dx = 10; dx < 16; dx++) {
            for (int dz = 8; dz < 18; dz++) {
                Location block = at(budgetArena, dx, 1, dz);
                assertFalse(Blocks.place(a, Material.STONE, block).isCancelled(), "placement allowed");
                placed.add(block.getBlock());
            }
        }
        FightChangeOptimized fightChange = m.getFightChange();
        RollbackScheduler.budgetNanos = 0;
        try {
            b.damage(1000, a);
            tickUntil(fightChange::isRollingBack, 300, "rollback started");
            tick(3);
            assertTrue(
                    placed.stream().anyMatch(block -> block.getType() == Material.STONE),
                    "a single rollback does not finish inside one tick");
            tickUntil(budgetArena::isAvailable, 2000, "arena available after rollback");
            assertTrue(
                    placed.stream().allMatch(block -> block.getType() == Material.AIR),
                    "every placed block rolled back");
        } finally {
            RollbackScheduler.budgetNanos = RollbackScheduler.DEFAULT_BUDGET_NANOS;
        }
        quit(a);
        quit(b);
    }

    @Test
    void staleRetryNeverRuns() {
        PlayerMock a = join("RollA8");
        PlayerMock b = join("RollB8");
        Match m = startMatch(staleLadder, a, b);
        Location block = farBlock(staleArena);
        assertFalse(Blocks.place(a, Material.STONE, block).isCancelled(), "placement allowed");
        TestWorld world = (TestWorld) staleArena.getCuboid().getWorld();
        int cx = block.getBlockX() >> 4;
        int cz = block.getBlockZ() >> 4;
        FightChangeOptimized fightChange = m.getFightChange();
        AtomicBoolean firstCompleted = new AtomicBoolean();
        AtomicBoolean firstFailed = new AtomicBoolean();
        AtomicBoolean secondCompleted = new AtomicBoolean();
        world.setDeferAsyncLoads(true);
        try {
            world.unloadChunk(cx, cz, false);
            fightChange.rollback(300, 100, () -> firstCompleted.set(true), () -> firstFailed.set(true));
            // The first attempt gives up on the chunk wait and schedules its retry 100 ticks later.
            tick(600 + 10);
            fightChange.rollback(300, 100, () -> secondCompleted.set(true), null);
            world.completeAsyncLoads();
            tick(400);
            assertTrue(secondCompleted.get(), "newer rollback completes");
            assertFalse(firstCompleted.get(), "stale rollback never completes");
            assertFalse(firstFailed.get(), "stale retry never reports a failure");
        } finally {
            world.setDeferAsyncLoads(false);
            world.completeAsyncLoads();
        }
        b.damage(1000, a);
        tickUntil(() -> !MatchManager.getInstance().getLiveMatches().contains(m), 600, "match no longer live");
        quit(a);
        quit(b);
    }

    @Test
    void changeDuringCleanupIsRolledBack() {
        PlayerMock a = join("RollA9");
        PlayerMock b = join("RollB9");
        Match m = startMatch(changeLadder, a, b);
        Location placed = at(changeArena, 2, 1, 2);
        assertFalse(Blocks.place(a, Material.STONE, placed).isCancelled(), "placement allowed");
        Block fire = farBlock(changeArena).getBlock();
        fire.setType(Material.FIRE);
        FightChangeOptimized fightChange = m.getFightChange();
        fightChange.trackFirePosition(fire);
        Location late = at(changeArena, 4, 1, 4);
        TestWorld world = (TestWorld) changeArena.getCuboid().getWorld();
        int cx = fire.getX() >> 4;
        int cz = fire.getZ() >> 4;
        world.setDeferAsyncLoads(true);
        try {
            b.damage(1000, a);
            tick(1);
            world.unloadChunk(cx, cz, false);
            tickUntil(() -> !fightChange.hasBlockChanges(), 300, "placed block restored");
            assertFalse(changeArena.isAvailable(), "arena busy until the fire chunk loads");

            // Recorded while the job waits for the fire chunk; the re-check after FIRE must restore it.
            fightChange.addBlockChange(new ChangedBlock(late.getBlock()));
            late.getBlock().setType(Material.STONE);
            world.completeAsyncLoads();
            tickUntil(() -> changeArena.isAvailable(), 1000, "arena available after rollback");
            assertEquals(Material.AIR, late.getBlock().getType(), "change recorded during cleanup rolled back");
            assertEquals(Material.AIR, fire.getType(), "fire extinguished");
        } finally {
            world.setDeferAsyncLoads(false);
            world.completeAsyncLoads();
        }
        quit(a);
        quit(b);
    }

    @Test
    void entitySweepIsBudgeted() {
        PlayerMock a = join("RollA10");
        PlayerMock b = join("RollB10");
        Match m = startMatch(entityLadder, a, b);
        Location drop = farBlock(entityArena);
        List<Item> items = new ArrayList<>();
        for (int i = 0; i < 200; i++) items.add(drop.getWorld().dropItem(drop, new ItemStack(Material.STONE)));
        FightChangeOptimized fightChange = m.getFightChange();
        RollbackScheduler.budgetNanos = 0;
        try {
            b.damage(1000, a);
            tickUntil(fightChange::isRollingBack, 300, "rollback started");
            tick(3);
            assertTrue(
                    items.stream().filter(Entity::isValid).count() > 100,
                    "one entity per step: the sweep does not finish inside a few ticks");
            tickUntil(entityArena::isAvailable, 2000, "arena available after rollback");
            assertTrue(items.stream().noneMatch(Entity::isValid), "every dropped item removed");
        } finally {
            RollbackScheduler.budgetNanos = RollbackScheduler.DEFAULT_BUDGET_NANOS;
        }
        quit(a);
        quit(b);
    }

    @Test
    void replacedSweepKeepsUnfinishedEntities() {
        PlayerMock a = join("RollA11");
        PlayerMock b = join("RollB11");
        Match m = startMatch(replaceLadder, a, b);
        // Two chunks past the arena's upper X, so no arena chunk sweep reaches these items.
        Location far = at(replaceArena, 0, 1, 0);
        far.setX(replaceArena.getCuboid().getUpperX() + 40.5);
        far.getChunk();
        FightChangeOptimized fightChange = m.getFightChange();
        List<Item> items = new ArrayList<>();
        for (int i = 0; i < 40; i++) {
            Item item = far.getWorld().dropItem(far, new ItemStack(Material.STONE));
            items.add(item);
            fightChange.addEntityChange(item);
        }
        AtomicBoolean done = new AtomicBoolean();
        RollbackScheduler.budgetNanos = 0;
        try {
            fightChange.rollback(300, 100, null, null);
            // Five ticks: the entity REQUEST step takes four, so the sweep has started by the fifth.
            tick(5);
            long removed = items.stream().filter(item -> !item.isValid()).count();
            assertTrue(removed > 0 && removed < 40, "some items removed, the rest still tracked");
            fightChange.rollback(300, 100, () -> done.set(true), null);
            RollbackScheduler.budgetNanos = RollbackScheduler.DEFAULT_BUDGET_NANOS;
            tickUntil(done::get, 1000, "replacement rollback finished");
            assertTrue(items.stream().noneMatch(Entity::isValid), "every tracked item removed");
        } finally {
            RollbackScheduler.budgetNanos = RollbackScheduler.DEFAULT_BUDGET_NANOS;
        }
        quit(a);
        quit(b);
    }

    @Test
    void lateFireInUnloadedChunkIsCleaned() {
        PlayerMock a = join("RollA12");
        PlayerMock b = join("RollB12");
        Match m = startMatch(lateFireLadder, a, b);
        FightChangeOptimized fightChange = m.getFightChange();
        Block first = farBlock(lateFireArena).getBlock();
        first.setType(Material.FIRE);
        fightChange.trackFirePosition(first);
        TestWorld world = (TestWorld) lateFireArena.getCuboid().getWorld();
        int cx = first.getX() >> 4;
        int cz = first.getZ() >> 4;
        Location secondLocation = at(lateFireArena, 18, 1, -18);
        assertFalse(
                sameChunk(secondLocation, first.getLocation())
                        || sameChunk(secondLocation, lateFireArena.getPosition1())
                        || sameChunk(secondLocation, lateFireArena.getPosition2()),
                "second fire chunk holds no spawn and is not the first");
        assertTrue(lateFireArena.getCuboid().contains(secondLocation), "second fire inside the arena");
        int cx2 = secondLocation.getBlockX() >> 4;
        int cz2 = secondLocation.getBlockZ() >> 4;
        world.setDeferAsyncLoads(true);
        try {
            b.damage(1000, a);
            tick(1);
            world.unloadChunk(cx, cz, false);
            tickUntil(
                    () -> !fightChange.hasBlockChanges() && !lateFireArena.isAvailable(),
                    300,
                    "rollback waits for the first fire chunk");

            // Tracked after the job started waiting; its chunk is unloaded again before the job reaches FIRE.
            world.getChunkAt(cx2, cz2);
            Block second = secondLocation.getBlock();
            second.setType(Material.FIRE);
            fightChange.trackFirePosition(second);
            world.unloadChunk(cx2, cz2, false);
            tickUntil(
                    () -> {
                        world.completeAsyncLoads();
                        return lateFireArena.isAvailable();
                    },
                    1500,
                    "arena available after the late fire is cleaned");
            assertEquals(Material.AIR, first.getType(), "first fire extinguished");
            assertEquals(Material.AIR, second.getType(), "late fire extinguished");
        } finally {
            world.setDeferAsyncLoads(false);
            world.completeAsyncLoads();
        }
        quit(a);
        quit(b);
    }

    @Test
    void placedMinecartOutsideTheChunkRangeIsRemoved() {
        PlayerMock a = join("RollA13");
        PlayerMock b = join("RollB13");
        startMatch(vehicleLadder, a, b);
        Location spot = at(vehicleArena, 2, 1, 2);
        ExplosiveMinecart cart = spot.getWorld().spawn(spot, ExplosiveMinecart.class);
        new BuildListener()
                .onEntityPlace(new EntityPlaceEvent(cart, a, spot.getBlock(), BlockFace.UP, EquipmentSlot.HAND));
        // Two chunks past the arena's upper X, so no arena chunk sweep reaches the cart.
        Location far = at(vehicleArena, 0, 1, 0);
        far.setX(vehicleArena.getCuboid().getUpperX() + 40.5);
        far.getChunk();
        cart.teleport(far);
        b.damage(1000, a);
        tickUntil(() -> vehicleArena.isAvailable(), 1000, "arena available after rollback");
        assertFalse(cart.isValid(), "placed minecart removed");
        quit(a);
        quit(b);
    }

    @Test
    void rollbackChunkSweepDoesNotRemoveEntitiesOutsideArenaCuboid() {
        PlayerMock a = join("RollA14");
        PlayerMock b = join("RollB14");
        startMatch(boundaryLadder, a, b);

        Location insideLoc = at(boundaryArena, 2, 1, 2);
        Item insideItem = insideLoc.getWorld().dropItem(insideLoc, new ItemStack(Material.STONE));

        // Same chunk as insideLoc, but above the cuboid's upper Y boundary.
        Location outsideSameChunk = new Location(
                insideLoc.getWorld(),
                insideLoc.getX(),
                boundaryArena.getCuboid().getUpperY() + 10.0,
                insideLoc.getZ());
        assertFalse(boundaryArena.getCuboid().contains(outsideSameChunk));
        Item outsideItem = outsideSameChunk.getWorld().dropItem(outsideSameChunk, new ItemStack(Material.DIAMOND));

        b.damage(1000, a);
        tickUntil(() -> boundaryArena.isAvailable(), 1000, "arena available after rollback");

        assertFalse(insideItem.isValid(), "entity inside arena cuboid removed");
        assertTrue(outsideItem.isValid(), "entity outside arena cuboid preserved even in same chunk");
        outsideItem.remove();
        quit(a);
        quit(b);
    }

    @Test
    void sharedNonBuildArenaIsSweptWhenItsMatchesEndTogether() {
        PlayerMock a1 = join("RollT1");
        PlayerMock b1 = join("RollT2");
        PlayerMock a2 = join("RollT3");
        PlayerMock b2 = join("RollT4");
        Match match1 = startMatch(sharedBasicLadder, a1, b1);
        Match match2 = startMatch(sharedBasicLadder, a2, b2);
        assertEquals(match1.getArena(), match2.getArena());

        Location spot = at(sharedBasicArena, 2, 1, 2);
        ArmorStand untracked = spot.getWorld().spawn(spot, ArmorStand.class);

        // Enough fire to spread each rollback over several ticks, so both final sweeps run while both matches are live.
        for (int x = 0; x < 10; x++)
            for (int z = 0; z < 5; z++) {
                match1.getFightChange()
                        .trackFirePosition(at(sharedBasicArena, x, 1, z).getBlock());
                match2.getFightChange()
                        .trackFirePosition(at(sharedBasicArena, x, 1, z).getBlock());
            }

        RollbackScheduler.budgetNanos = 0;
        try {
            b1.damage(1000, a1);
            b2.damage(1000, a2);
            tickUntil(
                    () -> !MatchManager.getInstance().getLiveMatches().contains(match1)
                            && !MatchManager.getInstance().getLiveMatches().contains(match2),
                    1000,
                    "both matches ended");
        } finally {
            RollbackScheduler.budgetNanos = RollbackScheduler.DEFAULT_BUDGET_NANOS;
        }

        assertFalse(untracked.isValid(), "untracked entity swept");
        quit(a1);
        quit(b1);
        quit(a2);
        quit(b2);
    }

    @Test
    void sharedNonBuildArenaRollbackPreservesConcurrentMatchEntities() {
        PlayerMock a1 = join("RollS1");
        PlayerMock b1 = join("RollS2");
        PlayerMock a2 = join("RollS3");
        PlayerMock b2 = join("RollS4");

        Match match1 = startMatch(sharedBasicLadder, a1, b1);
        Match match2 = startMatch(sharedBasicLadder, a2, b2);
        assertEquals(sharedBasicArena, match1.getArena());
        assertEquals(sharedBasicArena, match2.getArena());

        Location spot = at(sharedBasicArena, 2, 1, 2);
        Item match1Drop = spot.getWorld().dropItem(spot, new ItemStack(Material.IRON_INGOT));
        match1.addEntityChange(match1Drop);
        Item match2Drop = spot.getWorld().dropItem(spot, new ItemStack(Material.GOLD_INGOT));
        match2.addEntityChange(match2Drop);

        // Ending match1 on the shared arena must remove match1's tracked entities without touching match2's.
        b1.damage(1000, a1);
        tickUntil(() -> !MatchManager.getInstance().getLiveMatches().contains(match1), 600, "match1 ended");
        tick(10);

        assertFalse(match1Drop.isValid(), "match1 tracked entity removed");
        assertTrue(match2Drop.isValid(), "concurrent match2 entity preserved on shared arena");

        // Ending match2 cleans up its entities as well.
        b2.damage(1000, a2);
        tickUntil(() -> !MatchManager.getInstance().getLiveMatches().contains(match2), 600, "match2 ended");
        tick(10);

        assertFalse(match2Drop.isValid(), "match2 tracked entity removed");
        quit(a1);
        quit(b1);
        quit(a2);
        quit(b2);
    }
}
