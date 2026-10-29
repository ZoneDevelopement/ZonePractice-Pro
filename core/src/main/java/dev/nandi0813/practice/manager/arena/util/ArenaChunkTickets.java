package dev.nandi0813.practice.manager.arena.util;

import dev.nandi0813.practice.ZonePractice;
import java.util.ArrayDeque;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.plugin.Plugin;

/**
 * Reference-counted plugin chunk tickets with one shared async loader. Loads are deduplicated per chunk and capped in
 * flight, so a burst of match starts or rollbacks queues instead of flooding the chunk system. Main thread only.
 */
public final class ArenaChunkTickets {

    /** Load order: running fights, then match starts, then cleanup, then prefetch. Cleanup also gets every 4th turn. */
    public enum Priority {
        ACTIVE,
        START,
        CLEANUP,
        PREFETCH
    }

    static final int MAX_IN_FLIGHT = 24;
    static final int MAX_PREFETCH_IN_FLIGHT = 4;
    private static final int CLEANUP_TURN = 4;

    private static final Map<World, Map<Long, Integer>> COUNTS = new HashMap<>();
    private static final Map<World, Map<Long, Request>> LOADING = new HashMap<>();
    private static final Map<Priority, ArrayDeque<Request>> QUEUES = new EnumMap<>(Priority.class);
    private static int inFlight;
    private static int prefetchInFlight;
    private static int dispatches;
    private static boolean pumping;

    private static final class Request {
        final World world;
        final int cx;
        final int cz;
        final CompletableFuture<Void> future = new CompletableFuture<>();
        Priority priority;
        boolean started;
        int loadOnly;

        Request(World world, int cx, int cz, Priority priority) {
            this.world = world;
            this.cx = cx;
            this.cz = cz;
            this.priority = priority;
        }
    }

    private ArenaChunkTickets() {}

    public static long key(int cx, int cz) {
        return (((long) cx) << 32) | (cz & 0xFFFFFFFFL);
    }

    public static CompletableFuture<Void> acquire(World world, int cx, int cz) {
        return acquire(world, cx, cz, Priority.START);
    }

    /** Holds a ticket on the chunk; the future completes once the chunk is loaded and ticketed. */
    public static CompletableFuture<Void> acquire(World world, int cx, int cz, Priority priority) {
        int refs = COUNTS.computeIfAbsent(world, _ -> new HashMap<>()).merge(key(cx, cz), 1, Integer::sum);
        if (world.isChunkLoaded(cx, cz)) {
            // A loaded chunk gets its ticket now, so it cannot unload before an async callback runs.
            if (refs == 1) world.addPluginChunkTicket(cx, cz, ZonePractice.getInstance());
            return CompletableFuture.completedFuture(null);
        }
        return ensureLoading(world, cx, cz, priority);
    }

    /** Loads the chunk through the shared queue without holding a ticket. */
    public static CompletableFuture<Void> load(World world, int cx, int cz, Priority priority) {
        Request request = ensureRequest(world, cx, cz, priority);
        if (request == null) return CompletableFuture.completedFuture(null);
        request.loadOnly++;
        return request.future;
    }

    /** Drops one load-only consumer added by load(); a queued load nobody wants any more is discarded. */
    public static void cancelLoad(World world, int cx, int cz) {
        Request request = pending(world, key(cx, cz));
        if (request == null) return;
        if (request.loadOnly > 0) request.loadOnly--;
        dropIfAbandoned(request);
    }

    /** Loads a chunk the caller already holds a ticket on; re-issues a load that failed, shares one that is running. */
    public static CompletableFuture<Void> ensureLoading(World world, int cx, int cz, Priority priority) {
        Request request = ensureRequest(world, cx, cz, priority);
        return request == null ? CompletableFuture.completedFuture(null) : request.future;
    }

    /** The queued or running load of the chunk, or null when the chunk is already loaded. */
    private static Request ensureRequest(World world, int cx, int cz, Priority priority) {
        if (world.isChunkLoaded(cx, cz)) return null;
        Map<Long, Request> loading = LOADING.computeIfAbsent(world, _ -> new HashMap<>());
        long key = key(cx, cz);
        Request request = loading.get(key);
        if (request != null) {
            // A more urgent caller moves the waiting load up; the old queue entry is skipped when polled.
            if (!request.started && priority.ordinal() < request.priority.ordinal()) {
                request.priority = priority;
                QUEUES.computeIfAbsent(priority, _ -> new ArrayDeque<>()).add(request);
            }
            return request;
        }
        request = new Request(world, cx, cz, priority);
        loading.put(key, request);
        QUEUES.computeIfAbsent(priority, _ -> new ArrayDeque<>()).add(request);
        pump();
        return request;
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
        Request request = pending(world, key);
        if (request != null) dropIfAbandoned(request);
    }

    public static void clear() {
        COUNTS.clear();
        LOADING.clear();
        QUEUES.clear();
        inFlight = 0;
        prefetchInFlight = 0;
        dispatches = 0;
    }

    /** Loads running right now. */
    public static int inFlight() {
        return inFlight;
    }

    /** Loads waiting for a free slot. */
    public static int queued() {
        int queued = 0;
        for (Map<Long, Request> loading : LOADING.values())
            for (Request request : loading.values()) if (!request.started) queued++;
        return queued;
    }

    private static void pump() {
        if (pumping) return;
        pumping = true;
        try {
            Request next;
            while (inFlight < MAX_IN_FLIGHT && (next = poll()) != null) start(next);
        } finally {
            pumping = false;
        }
    }

    private static Request poll() {
        if (++dispatches % CLEANUP_TURN == 0) {
            Request cleanup = pollQueue(Priority.CLEANUP);
            if (cleanup != null) return cleanup;
        }
        for (Priority priority : Priority.values()) {
            if (priority == Priority.PREFETCH && prefetchInFlight >= MAX_PREFETCH_IN_FLIGHT) continue;
            Request request = pollQueue(priority);
            if (request != null) return request;
        }
        return null;
    }

    private static Request pollQueue(Priority priority) {
        ArrayDeque<Request> queue = QUEUES.get(priority);
        if (queue == null) return null;
        Request request;
        while ((request = queue.poll()) != null) {
            if (!request.started && request.priority == priority && !request.future.isDone()) return request;
        }
        return null;
    }

    private static void start(Request request) {
        request.started = true;
        inFlight++;
        if (request.priority == Priority.PREFETCH) prefetchInFlight++;
        request.world.getChunkAtAsync(request.cx, request.cz).whenComplete((chunk, error) -> {
            if (Bukkit.isPrimaryThread()) finish(request, error);
            else if (ZonePractice.getInstance().isEnabled())
                Bukkit.getScheduler().runTask(ZonePractice.getInstance(), () -> finish(request, error));
        });
    }

    private static void finish(Request request, Throwable error) {
        inFlight = Math.max(0, inFlight - 1);
        if (request.priority == Priority.PREFETCH) prefetchInFlight = Math.max(0, prefetchInFlight - 1);
        long key = key(request.cx, request.cz);
        Map<Long, Request> loading = LOADING.get(request.world);
        if (loading != null && loading.get(key) == request) {
            loading.remove(key);
            if (loading.isEmpty()) LOADING.remove(request.world);
        }
        Plugin plugin = ZonePractice.getInstance();
        if (error != null) {
            request.future.completeExceptionally(error);
        } else {
            if (plugin.isEnabled() && count(request.world, key) > 0)
                request.world.addPluginChunkTicket(request.cx, request.cz, plugin);
            request.future.complete(null);
        }
        if (plugin.isEnabled()) pump();
    }

    private static int count(World world, long key) {
        Map<Long, Integer> counts = COUNTS.get(world);
        return counts == null ? 0 : counts.getOrDefault(key, 0);
    }

    private static Request pending(World world, long key) {
        Map<Long, Request> loading = LOADING.get(world);
        return loading == null ? null : loading.get(key);
    }

    // A queued load with no ticket holder and no load-only consumer is discarded before it runs.
    private static void dropIfAbandoned(Request request) {
        if (request.started || request.loadOnly > 0) return;
        long key = key(request.cx, request.cz);
        if (count(request.world, key) > 0) return;
        Map<Long, Request> loading = LOADING.get(request.world);
        if (loading != null && loading.get(key) == request) {
            loading.remove(key);
            if (loading.isEmpty()) LOADING.remove(request.world);
        }
        request.future.complete(null);
    }
}
