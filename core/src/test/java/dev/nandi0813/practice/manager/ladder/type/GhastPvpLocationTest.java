package dev.nandi0813.practice.manager.ladder.type;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import dev.nandi0813.practice.testkit.PluginTestBase;
import org.bukkit.Location;
import org.bukkit.World;
import org.junit.jupiter.api.Test;

// Extends PluginTestBase because loading GhastPvp reads config.yml through ConfigManager.
final class GhastPvpLocationTest extends PluginTestBase {

    @Test
    void ghastGoesBehindTheSpawnAwayFromTheEnemy() {
        World world = server.addSimpleWorld("ghast-location");
        Location spawn = new Location(world, 0, 64, 0);
        Location enemy = new Location(world, 20, 64, 0);

        Location at = GhastPvp.ghastLocation(spawn, enemy, 6, 2);

        assertSame(world, at.getWorld());
        assertEquals(-6, at.getX(), 1e-9);
        assertEquals(66, at.getY(), 1e-9);
        assertEquals(0, at.getZ(), 1e-9);
    }

    @Test
    void sameSpotGoesBehindTheFacing() {
        // Yaw 0 faces +Z, so "behind" is -Z.
        Location spawn = new Location(null, 0, 64, 0, 0f, 0f);
        Location enemy = new Location(null, 0, 64, 0);

        Location at = GhastPvp.ghastLocation(spawn, enemy, 6, 2);

        assertEquals(0, at.getX(), 1e-9);
        assertEquals(66, at.getY(), 1e-9);
        assertEquals(-6, at.getZ(), 1e-9);
    }
}
