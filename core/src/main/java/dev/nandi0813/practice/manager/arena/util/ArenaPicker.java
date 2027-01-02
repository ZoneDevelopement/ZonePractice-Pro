package dev.nandi0813.practice.manager.arena.util;

import dev.nandi0813.practice.manager.arena.arenas.Arena;
import dev.nandi0813.practice.manager.arena.arenas.interfaces.NormalArena;
import dev.nandi0813.practice.manager.ladder.abstraction.Ladder;
import java.util.List;
import java.util.Random;
import org.bukkit.Location;

/** Picks arenas, preferring ones whose spawn chunks are already loaded so a start loads fewer chunks. */
public final class ArenaPicker {

    // The rest of the picks ignore warmth, so recently used maps do not crowd out the others.
    static final double WARM_PREFERENCE = 0.75;

    private ArenaPicker() {}

    public static Arena pick(Ladder ladder, List<Arena> arenas, Random random) {
        if (arenas.isEmpty()) return null;
        List<Arena> warm = arenas.stream()
                .filter(arena -> spawnsLoaded(arena.getAvailableArena(ladder)))
                .toList();
        if (!warm.isEmpty() && random.nextDouble() < WARM_PREFERENCE) return warm.get(random.nextInt(warm.size()));
        return arenas.get(random.nextInt(arenas.size()));
    }

    /** True when the arena has spawns and every spawn chunk is loaded. */
    public static boolean spawnsLoaded(NormalArena arena) {
        if (arena == null) return false;
        List<Location> spawns = arena.getStandingLocations();
        if (spawns.isEmpty()) return false;
        for (Location spawn : spawns) {
            if (spawn.getWorld() == null
                    || !spawn.getWorld().isChunkLoaded(spawn.getBlockX() >> 4, spawn.getBlockZ() >> 4)) return false;
        }
        return true;
    }
}
