package dev.nandi0813.practice.manager.fight.match;

import static org.junit.jupiter.api.Assertions.*;

import dev.nandi0813.practice.testkit.PluginTestBase;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.junit.jupiter.api.Test;

class MatchFreeSpawnTest extends PluginTestBase {

    @Test
    void stoneAtFeetRaisesSpawnOneBlock() {
        World world = server.getWorlds().getFirst();
        Location spawn = new Location(world, 300.5, 70, 300.5);
        Block feet = world.getBlockAt(300, 70, 300);
        feet.setType(Material.STONE);
        try {
            Location free = Match.freeSpawn(spawn);
            assertEquals(71.0D, free.getY());
            assertEquals(spawn.getX(), free.getX());
        } finally {
            feet.setType(Material.AIR);
        }
    }

    @Test
    void freeSpawnIsUnchanged() {
        World world = server.getWorlds().getFirst();
        Location spawn = new Location(world, 301.5, 70, 301.5);
        assertEquals(70.0D, Match.freeSpawn(spawn).getY());
    }

    @Test
    void blockedSpawnReturnsOriginal() {
        World world = server.getWorlds().getFirst();
        Location spawn = new Location(world, 302.5, 70, 302.5);
        for (int y = 70; y <= 80; y++) {
            world.getBlockAt(302, y, 302).setType(Material.STONE);
        }
        try {
            assertSame(spawn, Match.freeSpawn(spawn));
        } finally {
            for (int y = 70; y <= 80; y++) {
                world.getBlockAt(302, y, 302).setType(Material.AIR);
            }
        }
    }
}
