package dev.nandi0813.practice.manager.arena.environment;

import java.util.Locale;

public enum ArenaWeather {
    DEFAULT, // Keeps the world's weather.
    CLEAR,
    RAIN;

    private static final ArenaWeather[] VALUES = values();

    public ArenaWeather next() {
        return VALUES[(ordinal() + 1) % VALUES.length];
    }

    public ArenaWeather previous() {
        return VALUES[(ordinal() - 1 + VALUES.length) % VALUES.length];
    }

    public static ArenaWeather parse(String name, ArenaWeather fallback) {
        if (name == null) return fallback;
        try {
            return valueOf(name.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return fallback;
        }
    }
}
