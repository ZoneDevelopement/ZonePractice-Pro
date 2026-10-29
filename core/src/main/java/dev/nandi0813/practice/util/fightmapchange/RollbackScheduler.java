package dev.nandi0813.practice.util.fightmapchange;

import dev.nandi0813.practice.ZonePractice;
import java.util.ArrayList;
import java.util.List;
import org.bukkit.Bukkit;
import org.bukkit.scheduler.BukkitTask;

/**
 * Runs every rollback from one task inside one shared per-tick time budget. Jobs take turns: each tick starts at the
 * next job and only that job is guaranteed MIN_STEPS, so total work per tick stays bounded however many rollbacks
 * run, and every job still progresses within a few ticks. A step is one block, one entity, one chunk sweep, one
 * bucketed entry or one fire position. Main thread only.
 */
public final class RollbackScheduler {

    public static final long DEFAULT_BUDGET_NANOS = 2_000_000L;
    // Tests lower it to check that a single rollback stays inside the per-tick limit.
    public static long budgetNanos = DEFAULT_BUDGET_NANOS;
    static final int MIN_STEPS = 10;

    interface Job {
        void run(long tickStart, boolean guaranteed);
    }

    private static final List<Job> JOBS = new ArrayList<>();
    private static int next;
    private static BukkitTask task;

    private RollbackScheduler() {}

    static void add(Job job) {
        if (!JOBS.contains(job)) JOBS.add(job);
        if (task == null && ZonePractice.getInstance().isEnabled())
            task = Bukkit.getScheduler().runTaskTimer(ZonePractice.getInstance(), RollbackScheduler::tick, 1L, 1L);
    }

    static void remove(Job job) {
        JOBS.remove(job);
    }

    static boolean hasTime(long tickStart) {
        return System.nanoTime() - tickStart < budgetNanos;
    }

    public static int jobs() {
        return JOBS.size();
    }

    public static void clear() {
        JOBS.clear();
        next = 0;
        if (task != null) {
            task.cancel();
            task = null;
        }
    }

    private static void tick() {
        if (JOBS.isEmpty()) {
            task.cancel();
            task = null;
            return;
        }
        long tickStart = System.nanoTime();
        List<Job> order = new ArrayList<>(JOBS);
        int start = next % order.size();
        next = start + 1;
        for (int i = 0; i < order.size(); i++) {
            if (i > 0 && !hasTime(tickStart)) break;
            Job job = order.get((start + i) % order.size());
            if (JOBS.contains(job)) job.run(tickStart, i == 0);
        }
    }
}
