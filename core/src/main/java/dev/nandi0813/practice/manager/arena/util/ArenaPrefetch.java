package dev.nandi0813.practice.manager.arena.util;

import dev.nandi0813.practice.ZonePractice;
import dev.nandi0813.practice.manager.arena.arenas.Arena;
import dev.nandi0813.practice.manager.arena.arenas.interfaces.NormalArena;
import dev.nandi0813.practice.manager.ladder.abstraction.normal.NormalLadder;
import dev.nandi0813.practice.manager.ladder.util.LadderUtil;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import org.bukkit.Bukkit;

/**
 * Loads the spawn chunks of an arena queued players are likely to get, so their match starts without waiting.
 * At most MAX_ARENAS arenas of at most MAX_CHUNKS chunks, each dropped after EXPIRY_TICKS. Main thread only.
 */
public final class ArenaPrefetch {

    static final int MAX_ARENAS = 2;
    static final int MAX_CHUNKS = 27;
    static final int EXPIRY_TICKS = 600;

    private static final Map<NormalArena, Held> HELD = new LinkedHashMap<>();

    private record Held(ChunkLease lease, int expiresAt) {}

    private ArenaPrefetch() {}

    public static void prefetch(NormalLadder ladder) {
        expire();
        Arena arena = LadderUtil.getAvailableArena(ladder);
        NormalArena target = arena == null ? null : arena.getAvailableArena(ladder);
        if (target == null) return;
        int expiresAt = Bukkit.getCurrentTick() + EXPIRY_TICKS;
        Held held = HELD.remove(target);
        if (held != null) {
            HELD.put(target, new Held(held.lease(), expiresAt));
            // The new expiry needs its own check.
            Bukkit.getScheduler().runTaskLater(ZonePractice.getInstance(), ArenaPrefetch::expire, EXPIRY_TICKS + 1L);
            return;
        }
        if (ArenaPicker.spawnsLoaded(target)) return;
        if (ChunkLease.keysAround(target.getStandingLocations(), 1).size() > MAX_CHUNKS) return;
        while (HELD.size() >= MAX_ARENAS) evictOldest();
        HELD.put(
                target,
                new Held(
                        ChunkLease.around(target.getStandingLocations(), 1, ArenaChunkTickets.Priority.PREFETCH),
                        expiresAt));
        Bukkit.getScheduler().runTaskLater(ZonePractice.getInstance(), ArenaPrefetch::expire, EXPIRY_TICKS + 1L);
    }

    public static int held() {
        return HELD.size();
    }

    public static void clear() {
        for (Held held : HELD.values()) held.lease().release();
        HELD.clear();
    }

    private static void expire() {
        int now = Bukkit.getCurrentTick();
        Iterator<Held> iterator = HELD.values().iterator();
        while (iterator.hasNext()) {
            Held held = iterator.next();
            if (held.expiresAt() > now) continue;
            held.lease().release();
            iterator.remove();
        }
    }

    private static void evictOldest() {
        Iterator<Held> iterator = HELD.values().iterator();
        iterator.next().lease().release();
        iterator.remove();
    }
}
