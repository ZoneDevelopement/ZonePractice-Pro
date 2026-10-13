package dev.nandi0813.practice.manager.fight.util;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.List;
import org.bukkit.Location;

/**
 * Hands out spawn points in a shuffled cycle, so players spread evenly before any point is reused.
 */
public class SpawnRotation {

    private final Deque<Location> queue = new ArrayDeque<>();

    /** Returns the next spawn point from the given list, or null if it is empty. */
    public Location next(List<Location> spawns) {
        if (queue.isEmpty()) {
            List<Location> cycle = new ArrayList<>(spawns);
            Collections.shuffle(cycle);
            queue.addAll(cycle);
        }
        return queue.poll();
    }

    /** Starts a fresh cycle on the next call. */
    public void reset() {
        queue.clear();
    }
}
