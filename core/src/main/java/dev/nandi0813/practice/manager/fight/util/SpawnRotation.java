package dev.nandi0813.practice.manager.fight.util;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import org.bukkit.Location;

/**
 * Hands out spawn points in a shuffled cycle, so players spread evenly before any point is reused.
 */
public class SpawnRotation {

    private final Deque<Location> queue = new ArrayDeque<>();
    private final List<Location> handedOut = new ArrayList<>();

    /** Returns the next spawn point from the given list, or null if it is empty. */
    public Location next(List<Location> spawns) {
        if (queue.isEmpty()) {
            List<Location> cycle = new ArrayList<>(spawns);
            Collections.shuffle(cycle);
            queue.addAll(cycle);
        }
        return queue.poll();
    }

    /**
     * Returns the spawn point farthest from the ones handed out in the current cycle, so players spread across the
     * arena. Returns null if the list is empty.
     */
    public Location nextSpread(List<Location> spawns) {
        if (spawns.isEmpty()) return null;
        if (handedOut.size() >= spawns.size()) handedOut.clear();

        List<Location> candidates = new ArrayList<>();
        for (Location spawn : spawns) {
            if (!handedOut.contains(spawn)) candidates.add(spawn);
        }

        Location pick;
        if (handedOut.isEmpty()) {
            pick = candidates.get(ThreadLocalRandom.current().nextInt(candidates.size()));
        } else {
            pick = candidates.get(0);
            double bestDistance = -1;
            for (Location candidate : candidates) {
                double minDistance = Double.MAX_VALUE;
                for (Location used : handedOut) {
                    minDistance = Math.min(minDistance, squaredDistance(candidate, used));
                }
                if (minDistance > bestDistance) {
                    bestDistance = minDistance;
                    pick = candidate;
                }
            }
        }

        handedOut.add(pick);
        return pick;
    }

    /** Starts a fresh cycle on the next call. */
    public void reset() {
        queue.clear();
        handedOut.clear();
    }

    private static double squaredDistance(Location a, Location b) {
        double dx = a.getX() - b.getX();
        double dy = a.getY() - b.getY();
        double dz = a.getZ() - b.getZ();
        return dx * dx + dy * dy + dz * dz;
    }
}
