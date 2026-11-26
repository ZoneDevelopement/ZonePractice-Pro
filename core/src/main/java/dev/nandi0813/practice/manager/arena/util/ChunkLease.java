package dev.nandi0813.practice.manager.arena.util;

import dev.nandi0813.practice.manager.arena.util.ArenaChunkTickets.Priority;
import dev.nandi0813.practice.util.Cuboid;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import org.bukkit.Location;
import org.bukkit.World;

/**
 * Chunks one owner (a match start, a bot match, a prefetch) keeps loaded until {@link #release()}. Ticketed chunks hold
 * a plugin ticket; border chunks are only loaded, since a ticket keeps its neighbours loaded on a real server.
 * Main thread only.
 */
public final class ChunkLease {

    private final World world;
    private final Set<Long> ticketed;
    private final Set<Long> border;
    private final CompletableFuture<Void> ready;
    private boolean released;

    private ChunkLease(World world, Set<Long> ticketed, Set<Long> border, Priority priority) {
        this.world = world;
        this.ticketed = Set.copyOf(ticketed);
        Set<Long> borderOnly = new LinkedHashSet<>(border);
        borderOnly.removeAll(ticketed);
        this.border = Set.copyOf(borderOnly);
        if (world == null) {
            this.ready = CompletableFuture.completedFuture(null);
            return;
        }
        List<CompletableFuture<Void>> loads = new ArrayList<>();
        for (long key : this.ticketed) loads.add(ArenaChunkTickets.acquire(world, x(key), z(key), priority));
        for (long key : this.border) loads.add(ArenaChunkTickets.load(world, x(key), z(key), priority));
        this.ready = CompletableFuture.allOf(loads.toArray(CompletableFuture[]::new));
    }

    /** Tickets the chunks within radius chunks of each location (only locations in the first location's world). */
    public static ChunkLease around(Collection<Location> locations, int radius, Priority priority) {
        return new ChunkLease(worldOf(locations), keysAround(locations, radius), Set.of(), priority);
    }

    /** Tickets every chunk of the cuboid and loads one ring of chunks around it. */
    public static ChunkLease cuboid(Cuboid cuboid, Priority priority) {
        World world = cuboid == null ? null : cuboid.getWorld();
        if (world == null) return new ChunkLease(null, Set.of(), Set.of(), priority);
        return new ChunkLease(world, cuboidKeys(cuboid, 0), cuboidKeys(cuboid, 1), priority);
    }

    public static Set<Long> keysAround(Collection<Location> locations, int radius) {
        World world = worldOf(locations);
        Set<Long> keys = new LinkedHashSet<>();
        for (Location location : locations) {
            if (location == null
                    || location.getWorld() == null
                    || !location.getWorld().equals(world)) continue;
            int cx = location.getBlockX() >> 4;
            int cz = location.getBlockZ() >> 4;
            for (int dx = -radius; dx <= radius; dx++)
                for (int dz = -radius; dz <= radius; dz++) keys.add(ArenaChunkTickets.key(cx + dx, cz + dz));
        }
        return keys;
    }

    public static Set<Long> cuboidKeys(Cuboid cuboid, int margin) {
        Set<Long> keys = new LinkedHashSet<>();
        for (int cx = (cuboid.getLowerX() >> 4) - margin; cx <= (cuboid.getUpperX() >> 4) + margin; cx++)
            for (int cz = (cuboid.getLowerZ() >> 4) - margin; cz <= (cuboid.getUpperZ() >> 4) + margin; cz++)
                keys.add(ArenaChunkTickets.key(cx, cz));
        return keys;
    }

    private static World worldOf(Collection<Location> locations) {
        for (Location location : locations)
            if (location != null && location.getWorld() != null) return location.getWorld();
        return null;
    }

    static int x(long key) {
        return (int) (key >> 32);
    }

    static int z(long key) {
        return (int) key;
    }

    public CompletableFuture<Void> ready() {
        return ready;
    }

    /** True while every chunk of the lease, border included, is loaded. */
    public boolean isLoaded() {
        if (world == null) return true;
        for (long key : ticketed) if (!world.isChunkLoaded(x(key), z(key))) return false;
        for (long key : border) if (!world.isChunkLoaded(x(key), z(key))) return false;
        return true;
    }

    public int size() {
        return ticketed.size() + border.size();
    }

    /** Drops the tickets; safe to call more than once. */
    public void release() {
        if (released) return;
        released = true;
        if (world == null) return;
        for (long key : ticketed) ArenaChunkTickets.release(world, x(key), z(key));
        for (long key : border) ArenaChunkTickets.cancelLoad(world, x(key), z(key));
    }
}
