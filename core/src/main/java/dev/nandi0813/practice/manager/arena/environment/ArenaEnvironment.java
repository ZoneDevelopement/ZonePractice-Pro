package dev.nandi0813.practice.manager.arena.environment;

import dev.nandi0813.practice.manager.arena.arenas.interfaces.NormalArena;
import dev.nandi0813.practice.util.playerutil.PlayerUtil;
import org.bukkit.WeatherType;
import org.bukkit.entity.Player;

/** Applies an arena's time and weather to a player. Both only change what that player sees. */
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
    }

    /** Restores the player's own world time setting and the real weather. */
    public static void reset(Player player) {
        PlayerUtil.setPlayerWorldTime(player);
        player.resetPlayerWeather();
    }
}
