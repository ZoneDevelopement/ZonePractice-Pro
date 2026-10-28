package dev.nandi0813.practice.manager.arena.util;

import dev.nandi0813.practice.ZonePractice;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import org.bukkit.World;
import org.bukkit.plugin.Plugin;

/** Reference-counted plugin chunk tickets, so overlapping rollbacks in one arena share them. Main thread only. */
public final class ArenaChunkTickets {

    private static final Map<World, Map<Long, Integer>> COUNTS = new HashMap<>();

    private ArenaChunkTickets() {}

    public static long key(int cx, int cz) {
        return (((long) cx) << 32) | (cz & 0xFFFFFFFFL);
    }

    public static CompletableFuture<Void> acquire(World world, int cx, int cz) {
        Plugin plugin = ZonePractice.getInstance();
        long key = key(cx, cz);
        int refs = COUNTS.computeIfAbsent(world, _ -> new HashMap<>()).merge(key, 1, Integer::sum);
        if (refs == 1) {
            // A loaded chunk gets its ticket now, so it cannot unload before an async callback runs.
            if (world.isChunkLoaded(cx, cz)) {
                world.addPluginChunkTicket(cx, cz, plugin);
                return CompletableFuture.completedFuture(null);
            }
            return world.getChunkAtAsync(cx, cz).thenAccept(chunk -> {
                if (plugin.isEnabled() && count(world, key) > 0) world.addPluginChunkTicket(cx, cz, plugin);
            });
        }
        if (world.isChunkLoaded(cx, cz)) return CompletableFuture.completedFuture(null);
        return world.getChunkAtAsync(cx, cz).thenAccept(chunk -> {});
    }

    public static void release(World world, int cx, int cz) {
        Map<Long, Integer> counts = COUNTS.get(world);
        if (counts == null) return;
        long key = key(cx, cz);
        Integer count = counts.get(key);
        if (count == null) return;
        if (count > 1) {
            counts.put(key, count - 1);
            return;
        }
        counts.remove(key);
        if (counts.isEmpty()) COUNTS.remove(world);
        Plugin plugin = ZonePractice.getInstance();
        if (plugin.isEnabled()) world.removePluginChunkTicket(cx, cz, plugin);
    }

    public static void clear() {
        COUNTS.clear();
    }

    private static int count(World world, long key) {
        Map<Long, Integer> counts = COUNTS.get(world);
        return counts == null ? 0 : counts.getOrDefault(key, 0);
    }
}
