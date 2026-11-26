package dev.nandi0813.practice.manager.ladder.enums;

public enum ItemPickupMode {
    ENABLED,
    DISABLED,
    PLAYER_DROPS,
    WHITELIST;

    public ItemPickupMode next() {
        return values()[(ordinal() + 1) % values().length];
    }

    /** Reads settings.itempickup: old boolean files map true to ENABLED and false to WHITELIST (the old "off" behavior). */
    public static ItemPickupMode parse(Object raw) {
        if (raw instanceof Boolean b) return b ? ENABLED : WHITELIST;
        if (raw instanceof String s) {
            for (ItemPickupMode mode : values()) if (mode.name().equalsIgnoreCase(s)) return mode;
        }
        return ENABLED;
    }
}
