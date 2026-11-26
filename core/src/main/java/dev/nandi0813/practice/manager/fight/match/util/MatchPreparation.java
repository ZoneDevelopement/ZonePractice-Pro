package dev.nandi0813.practice.manager.fight.match.util;

import dev.nandi0813.practice.ZonePractice;
import dev.nandi0813.practice.manager.fight.match.Match;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Map;
import org.bukkit.Bukkit;
import org.bukkit.scheduler.BukkitTask;

/**
 * Starts human matches once their arena chunks are loaded. At most MAX_STARTS_PER_TICK matches start in one tick, so
 * a burst of matches does not set up in a single tick; a match whose arena does not load within TIMEOUT_TICKS is
 * cancelled. Main thread only.
 */
public final class MatchPreparation {

    static final int TIMEOUT_TICKS = 200;
    static final int MAX_STARTS_PER_TICK = 2;

    private static final Map<Match, Integer> WAITING = new LinkedHashMap<>();
    private static BukkitTask task;
    private static int startsTick = -1;
    private static int startsThisTick;

    private MatchPreparation() {}

    public static void prepare(Match match) {
        if (WAITING.isEmpty() && match.isArenaReady() && takeStartSlot()) {
            match.beginStart();
            return;
        }
        WAITING.put(match, 0);
        if (task == null)
            task = Bukkit.getScheduler().runTaskTimer(ZonePractice.getInstance(), MatchPreparation::tick, 1L, 1L);
    }

    public static void cancel(Match match) {
        WAITING.remove(match);
    }

    public static int waiting() {
        return WAITING.size();
    }

    public static void clear() {
        WAITING.clear();
        if (task != null) {
            task.cancel();
            task = null;
        }
    }

    private static boolean takeStartSlot() {
        int tick = Bukkit.getCurrentTick();
        if (tick != startsTick) {
            startsTick = tick;
            startsThisTick = 0;
        }
        if (startsThisTick >= MAX_STARTS_PER_TICK) return false;
        startsThisTick++;
        return true;
    }

    private static void tick() {
        for (Match match : new ArrayList<>(WAITING.keySet())) {
            if (!WAITING.containsKey(match)) continue;
            if (match.isArenaReady()) {
                if (!takeStartSlot()) continue;
                WAITING.remove(match);
                match.beginStart();
            } else if (WAITING.merge(match, 1, Integer::sum) > TIMEOUT_TICKS) {
                WAITING.remove(match);
                match.failArenaLoad();
            }
        }
        if (WAITING.isEmpty() && task != null) {
            task.cancel();
            task = null;
        }
    }
}
