package dev.nandi0813.practice.manager.arena.listener;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.nandi0813.practice.ZonePractice;
import dev.nandi0813.practice.manager.arena.ArenaManager;
import dev.nandi0813.practice.manager.arena.arenas.Arena;
import dev.nandi0813.practice.manager.arena.arenas.ArenaCopy;
import dev.nandi0813.practice.manager.arena.util.ArenaWorldUtil;
import dev.nandi0813.practice.manager.ladder.abstraction.normal.NormalLadder;
import dev.nandi0813.practice.manager.ladder.enums.LadderType;
import dev.nandi0813.practice.manager.ladder.enums.WeightClassType;
import dev.nandi0813.practice.testkit.Fixtures;
import dev.nandi0813.practice.testkit.PluginTestBase;
import dev.nandi0813.practice.testkit.TestWorld;
import dev.nandi0813.practice.util.Cuboid;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Item;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

final class ArenaCopyAsyncTest extends PluginTestBase {

    static NormalLadder buildLadder;

    @BeforeAll
    static void setUpLadder() {
        buildLadder = Fixtures.ladder("AsyncCopyBuild", LadderType.BUILD, WeightClassType.UNRANKED);
    }

    @Test
    void copyWaitsForAsyncChunkLoadsCopiesBlocksAndReleasesTickets() {
        Arena arena = Fixtures.buildArena("AsyncCopyArena", buildLadder);
        shrinkArenaCuboid(arena, 18, 6, 18);
        Cuboid sourceCuboid = arena.getCuboid();
        TestWorld sourceWorld = (TestWorld) sourceCuboid.getWorld();
        TestWorld copyWorld = (TestWorld) ArenaWorldUtil.getCopyWorld(sourceWorld);
        assertNotNull(copyWorld);

        // Place distinct blocks inside the source arena.
        Location markerLoc = sourceCuboid.getLowerNE().clone().add(2, 1, 2);
        markerLoc.getBlock().setType(Material.DIAMOND_BLOCK);
        Location markerLoc2 = sourceCuboid.getLowerNE().clone().add(4, 2, 3);
        markerLoc2.getBlock().setType(Material.OAK_PLANKS);

        int srcChunkX = markerLoc.getBlockX() >> 4;
        int srcChunkZ = markerLoc.getBlockZ() >> 4;
        sourceWorld.unloadChunk(srcChunkX, srcChunkZ, false);
        sourceWorld.setDeferAsyncLoads(true);
        copyWorld.setDeferAsyncLoads(true);

        try {
            Location copyOrigin = ZonePractice.getArenaCopyUtilListener().createCopy(null, arena);
            assertNotNull(copyOrigin);
            assertTrue(arena.isCopying(), "arena enters copying state");

            tick(5);
            assertFalse(sourceWorld.isChunkLoaded(srcChunkX, srcChunkZ), "copy never sync-loads source chunks");
            assertTrue(arena.isCopying(), "copy waits for async chunk loads");

            tickUntil(
                    () -> {
                        sourceWorld.completeAsyncLoads();
                        copyWorld.completeAsyncLoads();
                        return !arena.isCopying();
                    },
                    600,
                    "async copy completion");

            assertEquals(1, arena.getCopies().size(), "copy registered on completion");
            ArenaCopy copy = arena.getCopies().getFirst();
            assertNotNull(copy.getCuboid());

            Block copied1 = copyOrigin.clone().add(2, 1, 2).getBlock();
            Block copied2 = copyOrigin.clone().add(4, 2, 3).getBlock();
            assertEquals(Material.DIAMOND_BLOCK, copied1.getType());
            assertEquals(Material.OAK_PLANKS, copied2.getType());

            // Chunk tickets are released after copying completes.
            assertFalse(sourceWorld.hasPluginTicket(srcChunkX, srcChunkZ), "source chunk ticket released");
            int dstChunkX = copyOrigin.getBlockX() >> 4;
            int dstChunkZ = copyOrigin.getBlockZ() >> 4;
            assertFalse(copyWorld.hasPluginTicket(dstChunkX, dstChunkZ), "destination chunk ticket released");
            assertFalse(ArenaCopyUtilListener.getCopyingCuboids().contains(copy.getCuboid()));
        } finally {
            sourceWorld.setDeferAsyncLoads(false);
            copyWorld.setDeferAsyncLoads(false);
            sourceWorld.completeAsyncLoads();
            copyWorld.completeAsyncLoads();
        }
    }

    @Test
    void deleteCopiesRemovesAllCopiesKeepsMainArenaCuboidAndRespectsCuboidBoundsForEntities() {
        Arena arena = Fixtures.buildArena("AsyncDeleteArena", buildLadder);
        shrinkArenaCuboid(arena, 12, 5, 12);
        Cuboid sourceCuboid = arena.getCuboid();
        TestWorld copyWorld = (TestWorld) ArenaWorldUtil.getCopyWorld(sourceCuboid.getWorld());
        assertNotNull(copyWorld);

        Location markerLoc = sourceCuboid.getLowerNE().clone().add(1, 1, 1);
        markerLoc.getBlock().setType(Material.EMERALD_BLOCK);

        // Create 3 copies so deleteCopies() must delete all 3 (regression test for shrinking-list loop bug).
        for (int i = 0; i < 3; i++) {
            assertNotNull(ZonePractice.getArenaCopyUtilListener().createCopy(null, arena));
            tickUntil(() -> !arena.isCopying(), 600, "copy " + (i + 1) + " complete");
        }
        assertEquals(3, arena.getCopies().size());

        ArenaCopy lastCopy = arena.getCopies().getLast();
        Cuboid lastCopyCuboid = lastCopy.getCuboid();
        Location insideCopy = lastCopyCuboid.getLowerNE().clone().add(1, 1, 1);
        assertEquals(Material.EMERALD_BLOCK, insideCopy.getBlock().getType());

        // Entity inside copy cuboid vs entity in the same chunk but OUTSIDE copy cuboid.
        Item insideItem = copyWorld.dropItem(insideCopy.clone().add(0.5, 1, 0.5), new ItemStack(Material.STONE));
        Location outsideSameChunk = new Location(
                copyWorld,
                lastCopyCuboid.getLowerX() + 1.5,
                lastCopyCuboid.getUpperY() + 15.0,
                lastCopyCuboid.getLowerZ() + 1.5);
        assertFalse(lastCopyCuboid.contains(outsideSameChunk));
        ArmorStand outsideStand = copyWorld.spawn(outsideSameChunk, ArmorStand.class);

        arena.deleteCopies();
        assertTrue(arena.getCopies().isEmpty(), "every copy removed from arena copy list");
        assertTrue(
                ArenaManager.getInstance().getArenaCuboids().containsKey(sourceCuboid),
                "deleting copies never removes the main arena cuboid");

        tickUntil(
                () -> !ArenaCopyUtilListener.getCopyingCuboids().contains(lastCopyCuboid),
                600,
                "async delete completion");

        assertEquals(Material.AIR, insideCopy.getBlock().getType(), "deleted copy blocks cleared");
        assertFalse(insideItem.isValid(), "entity inside deleted copy removed");
        assertTrue(outsideStand.isValid(), "entity outside deleted copy cuboid preserved even in same chunk");
        assertFalse(
                ArenaManager.getInstance().getArenaCuboids().containsKey(lastCopyCuboid),
                "deleted copy cuboid unregistered after cleanup");
        outsideStand.remove();
    }

    @Test
    void failedCopyClearsPastedBlocksBeforeFreeingItsSpot() {
        Arena arena = Fixtures.buildArena("AsyncFailArena", buildLadder);
        // More chunks than the copy loads ahead.
        shrinkArenaCuboid(arena, 12, 5, 160);
        arena.getCuboid().getLowerNE().clone().add(1, 1, 1).getBlock().setType(Material.EMERALD_BLOCK);
        TestWorld copyWorld =
                (TestWorld) ArenaWorldUtil.getCopyWorld(arena.getCuboid().getWorld());
        assertNotNull(copyWorld);
        copyWorld.setDeferAsyncLoads(true);

        try {
            Location copyOrigin = ZonePractice.getArenaCopyUtilListener().createCopy(null, arena);
            assertNotNull(copyOrigin);
            Cuboid copyCuboid = ArenaCopyUtilListener.getCopyingCuboids().getLast();
            Block pasted = copyOrigin.clone().add(1, 1, 1).getBlock();

            // The first chunks load and are pasted; the next one never loads, so the copy times out.
            tick(2);
            copyWorld.completeAsyncLoads();
            tickUntil(() -> pasted.getType() == Material.EMERALD_BLOCK, 100, "first chunk pasted");
            tickUntil(() -> !arena.isCopying(), 1000, "copy timed out");
            assertTrue(arena.getCopies().isEmpty(), "failed copy is not registered");
            assertTrue(
                    ArenaManager.getInstance().getArenaCuboids().containsKey(copyCuboid),
                    "spot stays reserved until it is cleared");

            tickUntil(
                    () -> {
                        copyWorld.completeAsyncLoads();
                        return !ArenaManager.getInstance().getArenaCuboids().containsKey(copyCuboid);
                    },
                    600,
                    "failed copy cleaned up");
            assertEquals(Material.AIR, pasted.getType(), "pasted blocks cleared");
        } finally {
            copyWorld.setDeferAsyncLoads(false);
            copyWorld.completeAsyncLoads();
        }
    }

    private static void shrinkArenaCuboid(Arena arena, int sizeX, int sizeY, int sizeZ) {
        Cuboid old = arena.getCuboid();
        ArenaManager.getInstance().getArenaCuboids().remove(old);
        Location c1 = new Location(old.getWorld(), old.getLowerX(), 60, old.getLowerZ());
        Location c2 =
                new Location(old.getWorld(), old.getLowerX() + sizeX - 1, 60 + sizeY - 1, old.getLowerZ() + sizeZ - 1);
        arena.setCorner1(c1);
        arena.setCorner2(c2);
        arena.createCuboid();
    }
}
