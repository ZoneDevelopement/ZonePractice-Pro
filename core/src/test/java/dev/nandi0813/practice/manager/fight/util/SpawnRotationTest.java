package dev.nandi0813.practice.manager.fight.util;

import static org.junit.jupiter.api.Assertions.*;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.bukkit.Location;
import org.junit.jupiter.api.Test;

class SpawnRotationTest {

    private static Location at(double x, double z) {
        return new Location(null, x, 64, z);
    }

    private static double distance(Location a, Location b) {
        return Math.hypot(a.getX() - b.getX(), a.getZ() - b.getZ());
    }

    @Test
    void nextSpreadKeepsFirstThreePicksApartOnSquareCorners() {
        List<Location> corners = List.of(at(0, 0), at(10, 0), at(10, 10), at(0, 10));
        for (int run = 0; run < 20; run++) {
            SpawnRotation rotation = new SpawnRotation();
            Location first = rotation.nextSpread(corners);
            Location second = rotation.nextSpread(corners);
            Location third = rotation.nextSpread(corners);

            double minPair =
                    Math.min(distance(first, second), Math.min(distance(first, third), distance(second, third)));
            assertTrue(minPair >= 10 - 1e-9, "first three picks too close: " + minPair);

            int firstIndex = corners.indexOf(first);
            assertEquals(corners.get((firstIndex + 2) % 4), second, "2nd pick should be the opposite corner");
        }
    }

    @Test
    void nextSpreadCoversEverySpawnBeforeRestarting() {
        List<Location> spawns = List.of(at(0, 0), at(10, 0), at(10, 10), at(0, 10), at(5, 5));
        SpawnRotation rotation = new SpawnRotation();

        Set<Integer> firstCycle = new HashSet<>();
        for (int i = 0; i < spawns.size(); i++) {
            firstCycle.add(spawns.indexOf(rotation.nextSpread(spawns)));
        }
        assertEquals(spawns.size(), firstCycle.size());

        assertTrue(spawns.contains(rotation.nextSpread(spawns)));
    }

    @Test
    void nextSpreadReturnsNullForEmptyList() {
        assertNull(new SpawnRotation().nextSpread(List.of()));
    }
}
