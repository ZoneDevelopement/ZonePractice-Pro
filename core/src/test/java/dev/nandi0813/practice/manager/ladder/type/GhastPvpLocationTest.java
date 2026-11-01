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
    void ghastSitsCenteredUnderTheSpawnPlatform() {
        World world = server.addSimpleWorld("ghast-location");
        Location spawn = new Location(world, 10.3, 64, -5.7, 90f, 0f);

        Location at = GhastPvp.ghastLocation(spawn);

        assertSame(world, at.getWorld());
        assertEquals(10.5, at.getX(), 1e-9);
        assertEquals(59.0, at.getY(), 1e-9);
        assertEquals(-5.5, at.getZ(), 1e-9);
        assertEquals(90f, at.getYaw(), 1e-3);
    }
}
