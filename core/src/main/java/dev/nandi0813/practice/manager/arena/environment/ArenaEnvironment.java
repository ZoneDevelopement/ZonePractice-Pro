package dev.nandi0813.practice.manager.arena.environment;

import dev.nandi0813.practice.manager.arena.arenas.interfaces.NormalArena;
import dev.nandi0813.practice.util.playerutil.PlayerUtil;
import org.bukkit.WeatherType;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.entity.Player;

/**
 * Applies an arena's time, weather and locator bar to a player. All of them only change what that player sees.
 */
public final class ArenaEnvironment {

    private ArenaEnvironment() {}

    public static void apply(Player player, NormalArena arena) {
        if (player == null || arena == null) return;

        ArenaTime time = arena.getArenaTime();
        if (time != ArenaTime.DEFAULT) player.setPlayerTime(time.getTicks(), false);

        switch (arena.getArenaWeather()) {
            case CLEAR -> player.setPlayerWeather(WeatherType.CLEAR);
            case RAIN -> player.setPlayerWeather(WeatherType.DOWNFALL);
            default -> {}
        }

        setLocatorRange(player, arena.isLocatorBar());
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
        if (range != null) range.setBaseValue(visible ? range.getDefaultValue() : 0);
    }
}
