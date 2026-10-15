package dev.nandi0813.practice.manager.arena.gate;

import dev.nandi0813.practice.manager.backend.ConfigManager;
import java.util.Locale;
import java.util.concurrent.ThreadLocalRandom;

public enum GateAnimation {
    INSTANT,
    SINK,
    RISE,
    SHRINK,
    DOORS,
    SHATTER,
    WAVE,
    RANDOM; // Must stay last: resolve() picks from the values before it.

    private static final GateAnimation[] VALUES = values();

    public GateAnimation next() {
        return VALUES[(ordinal() + 1) % VALUES.length];
    }

    public GateAnimation previous() {
        return VALUES[(ordinal() - 1 + VALUES.length) % VALUES.length];
    }

    public GateAnimation resolve() {
        if (this != RANDOM) return this;
        return VALUES[ThreadLocalRandom.current().nextInt(VALUES.length - 1)];
    }

    public static GateAnimation parse(String name, GateAnimation fallback) {
        if (name == null) return fallback;
        try {
            return valueOf(name.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return fallback;
        }
    }

    public static GateAnimation getDefault() {
        return parse(ConfigManager.getString("ARENA.GATES.DEFAULT-ANIMATION"), SINK);
    }
}
