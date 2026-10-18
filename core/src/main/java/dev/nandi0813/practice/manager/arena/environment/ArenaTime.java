package dev.nandi0813.practice.manager.arena.environment;

import java.util.Locale;
import lombok.Getter;

public enum ArenaTime {
    DEFAULT(-1), // Keeps the player's own world time setting.
    SUNRISE(24000),
    DAY(6000),
    SUNSET(12000),
    NIGHT(18000);

    private static final ArenaTime[] VALUES = values();

    @Getter
    private final long ticks;

    ArenaTime(long ticks) {
        this.ticks = ticks;
    }

    public ArenaTime next() {
        return VALUES[(ordinal() + 1) % VALUES.length];
    }

    public ArenaTime previous() {
        return VALUES[(ordinal() - 1 + VALUES.length) % VALUES.length];
    }

    public static ArenaTime parse(String name, ArenaTime fallback) {
        if (name == null) return fallback;
        try {
            return valueOf(name.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return fallback;
        }
    }
}
