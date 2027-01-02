package dev.nandi0813.practice.manager.arena.environment;

import dev.nandi0813.practice.manager.arena.arenas.interfaces.NormalArena;
import dev.nandi0813.practice.util.playerutil.PlayerUtil;
import org.bukkit.WeatherType;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.Nullable;

/**
 * Applies an arena's time, weather and locator bar to a player. All of them only change what that player sees.
 */
public final class ArenaEnvironment {

    // The value players have in vanilla. AttributeInstance#getDefaultValue returns 0 here, the default of the
    // attribute.
    static final double LOCATOR_RANGE = 6.0E7;

    private ArenaEnvironment() {}

    public static void apply(Player player, NormalArena arena) {
        apply(player, arena, null, null, null);
    }

    public static void apply(
            Player player,
            NormalArena arena,
            @Nullable ArenaTime timeOverride,
            @Nullable ArenaWeather weatherOverride,
            @Nullable Boolean locatorBarOverride) {
        if (player == null || arena == null) return;

        ArenaTime time = timeOverride != null ? timeOverride : arena.getArenaTime();
        if (time != ArenaTime.DEFAULT) player.setPlayerTime(time.getTicks(), false);
        else if (timeOverride != null) PlayerUtil.setPlayerWorldTime(player);

        ArenaWeather weather = weatherOverride != null ? weatherOverride : arena.getArenaWeather();
        switch (weather) {
            case CLEAR -> player.setPlayerWeather(WeatherType.CLEAR);
            case RAIN -> player.setPlayerWeather(WeatherType.DOWNFALL);
            default -> {
                if (weatherOverride != null) player.resetPlayerWeather();
            }
        }

        boolean locatorBar = locatorBarOverride != null ? locatorBarOverride : arena.isLocatorBar();
        setLocatorRange(player, locatorBar);
    }

    /** Restores the player's own world time setting, the real weather and the locator bar range. */
    public static void reset(Player player) {
        PlayerUtil.setPlayerWorldTime(player);
        player.resetPlayerWeather();
        setLocatorRange(player, true);
    }

    /** The locator bar only lists players the viewer can see, so match visibility limits it to the match. */
    private static void setLocatorRange(Player player, boolean visible) {
        AttributeInstance range = player.getAttribute(Attribute.WAYPOINT_RECEIVE_RANGE);
        if (range != null) range.setBaseValue(visible ? LOCATOR_RANGE : 0);
    }
}
