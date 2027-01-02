package dev.nandi0813.practice.manager.queue;

import dev.nandi0813.practice.ZonePractice;
import dev.nandi0813.practice.manager.backend.ConfigManager;
import dev.nandi0813.practice.manager.ladder.abstraction.normal.NormalLadder;
import java.util.ArrayList;
import java.util.List;

/**
 * Central switch for the ranked and unranked queue modes ({@code QUEUE.RANKED.ENABLED} /
 * {@code QUEUE.UNRANKED.ENABLED}). Disabling a mode only hides or blocks it; stored data is never changed,
 * so flipping the flag back restores everything. Both modes can't be off: unranked then stays enabled.
 */
public final class QueueModes {

    static final List<String> RANKED_TOKENS = List.of(
            "%ranked_",
            "%elo%",
            "%global_elo%",
            "%current_elo%",
            "%elo_progress_percent%",
            "%rankedState%",
            "%requiredDivision%",
            "%lb_elo_",
            "%is_ranked_requirement%");

    static final List<String> UNRANKED_TOKENS = List.of("%unranked_");

    private QueueModes() {}

    public static boolean resolveUnranked(boolean ranked, boolean unranked) {
        return unranked || !ranked;
    }

    public static boolean rankedEnabled() {
        return ConfigManager.getBoolean("QUEUE.RANKED.ENABLED", true);
    }

    public static boolean unrankedEnabled() {
        return resolveUnranked(rankedEnabled(), ConfigManager.getBoolean("QUEUE.UNRANKED.ENABLED", true));
    }

    public static boolean isEnabled(boolean ranked) {
        return ranked ? rankedEnabled() : unrankedEnabled();
    }

    public static boolean canRanked(NormalLadder ladder) {
        return rankedEnabled() && ladder.isRanked();
    }

    public static boolean canUnranked(NormalLadder ladder) {
        return unrankedEnabled() && ladder.isUnranked();
    }

    public static boolean isVisible(NormalLadder ladder) {
        return canRanked(ladder) || canUnranked(ladder);
    }

    public static void validateConfig() {
        if (!ConfigManager.getBoolean("QUEUE.RANKED.ENABLED", true)
                && !ConfigManager.getBoolean("QUEUE.UNRANKED.ENABLED", true)) {
            ZonePractice.getInstance()
                    .getLogger()
                    .warning("QUEUE.RANKED.ENABLED and QUEUE.UNRANKED.ENABLED are both false; unranked stays enabled.");
        }
    }

    public static List<String> filterLore(List<String> lore) {
        return filterLore(lore, rankedEnabled(), unrankedEnabled());
    }

    /** Drops lore lines of disabled modes, then tidies blank lines left around them. */
    public static List<String> filterLore(List<String> lore, boolean ranked, boolean unranked) {
        if (lore == null) return null;

        List<String> kept = new ArrayList<>();
        boolean dropped = false;
        for (String line : lore) {
            if ((!ranked && containsAny(line, RANKED_TOKENS)) || (!unranked && containsAny(line, UNRANKED_TOKENS))) {
                dropped = true;
            } else {
                kept.add(line);
            }
        }
        if (!dropped) return new ArrayList<>(lore);

        List<String> out = new ArrayList<>();
        for (String line : kept) {
            String last = out.isEmpty() ? null : out.get(out.size() - 1);
            if (line.isBlank()) {
                if (last == null || last.isBlank() || last.contains("<st>")) continue;
            } else if (line.contains("<st>") && last != null && last.isBlank()) {
                out.remove(out.size() - 1);
            }
            out.add(line);
        }
        while (!out.isEmpty() && out.get(out.size() - 1).isBlank()) out.remove(out.size() - 1);
        return out;
    }

    private static boolean containsAny(String line, List<String> tokens) {
        if (line == null) return false;
        for (String token : tokens) if (line.contains(token)) return true;
        return false;
    }
}
