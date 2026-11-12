package dev.nandi0813.practice.manager.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.nandi0813.api.Interface.ArenaLease;
import dev.nandi0813.practice.manager.arena.ArenaManager;
import dev.nandi0813.practice.manager.arena.arenas.Arena;
import dev.nandi0813.practice.testkit.Fixtures;
import dev.nandi0813.practice.testkit.PluginTestBase;
import dev.nandi0813.practice.util.Cuboid;
import java.util.ArrayList;
import java.util.List;
import org.bukkit.plugin.Plugin;
import org.bukkit.util.BoundingBox;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.plugin.PluginMock;

@Tag("plugin")
class ArenaLeaseRegistryTest extends PluginTestBase {

    private final List<ArenaLease> leases = new ArrayList<>();

    @AfterEach
    void tearDown() {
        for (ArenaLease lease : leases) lease.release();
        leases.clear();
    }

    private ArenaLease lease(Plugin owner, String arenaName) {
        ArenaLease lease = ArenaLeaseRegistry.getInstance().lease(owner, arenaName);
        if (lease != null) leases.add(lease);
        return lease;
    }

    @Test
    void nonBuildArenaLeasesOverlap() {
        Arena arena = Fixtures.arena("lease-basic-arena");

        ArenaLease first = lease(plugin, arena.getName());
        ArenaLease second = lease(plugin, arena.getName());

        assertNotNull(first);
        assertNotNull(second);
        assertEquals(arena.getName(), first.getArenaName());
        assertEquals(arena.getName(), second.getArenaName());
        assertFalse(first.isBuild());

        first.release();
        second.release();
        assertEquals(0, ArenaManager.getInstance().getBotLeaseCount());
    }

    @Test
    void buildArenaAndItsCopyAreExclusive() {
        Arena build = Fixtures.buildArena("lease-build-arena", 1);

        ArenaLease original = lease(plugin, build.getName());
        ArenaLease copy = lease(plugin, build.getName());

        assertNotNull(original);
        assertNotNull(copy);
        assertNull(lease(plugin, build.getName()));
        assertNotEquals(original.getArenaName(), copy.getArenaName());
        assertTrue(original.isBuild());
        assertTrue(copy.isBuild());
        assertEquals("lease-build-arena", copy.getOriginalArenaName());

        original.release();
        assertNotNull(lease(plugin, build.getName()));
    }

    @Test
    void unknownOrDisabledArenaGivesNoLease() {
        assertNull(lease(plugin, "lease-missing"));

        Arena disabled = Fixtures.arena("lease-disabled-arena");
        disabled.setEnabled(false);
        assertNull(lease(plugin, disabled.getName()));
    }

    @Test
    void releaseIsIdempotentAndUnregisterAllReleasesOnlyTheOwnersLeases() {
        Arena arena = Fixtures.arena("lease-owner-arena");
        Plugin other = PluginMock.builder().withPluginName("LeaseOther").build();

        ArenaLease mine = lease(plugin, arena.getName());
        ArenaLease theirs = lease(other, arena.getName());
        assertTrue(mine.isActive());

        mine.release();
        mine.release();
        assertFalse(mine.isActive());
        assertEquals(1, ArenaManager.getInstance().getBotLeaseCount());

        ArenaLeaseRegistry.getInstance().unregisterAll(other);
        assertFalse(theirs.isActive());
        assertEquals(0, ArenaManager.getInstance().getBotLeaseCount());
    }

    @Test
    void boundsCoverTheArenaBlocksWithAnExclusiveUpperCorner() {
        Arena arena = Fixtures.arena("lease-bounds-arena");
        Cuboid cuboid = arena.getCuboid();

        ArenaLease lease = lease(plugin, arena.getName());

        assertNotNull(lease);
        assertEquals(
                new BoundingBox(
                        cuboid.getLowerX(),
                        cuboid.getLowerY(),
                        cuboid.getLowerZ(),
                        cuboid.getUpperX() + 1,
                        cuboid.getUpperY() + 1,
                        cuboid.getUpperZ() + 1),
                lease.getBounds());
        assertEquals(cuboid.getWorld(), lease.getWorld());
    }
}
