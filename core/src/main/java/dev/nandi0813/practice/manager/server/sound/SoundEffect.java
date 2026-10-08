package dev.nandi0813.practice.manager.server.sound;

import dev.nandi0813.practice.manager.backend.ConfigManager;
import lombok.Getter;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Locale;

public class SoundEffect {

    @Getter
    private final boolean enabled;
    private final Sound sound;
    private final float volume;
    private final float pitch;

    SoundEffect() {
        this.enabled = false;
        this.sound = null;
        this.volume = 0;
        this.pitch = 0;
    }

    public SoundEffect(String name) {
        this.enabled = ConfigManager.getBoolean("SOUNDS." + name + ".ENABLED");
        this.sound = enabled ? resolveSound(ConfigManager.getString("SOUNDS." + name + ".SOUND")) : null;
        this.volume = (float) ConfigManager.getDouble("SOUNDS." + name + ".VOLUME");
        this.pitch = (float) ConfigManager.getDouble("SOUNDS." + name + ".PITCH");
    }

    private static Sound resolveSound(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Sound cannot be blank");
        }

        String normalized = value.trim();
        try {
            return Sound.valueOf(normalized.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            NamespacedKey key = NamespacedKey.fromString(normalized.toLowerCase(Locale.ROOT));
            Sound sound = key != null ? Registry.SOUNDS.get(key) : null;
            if (sound == null) {
                throw new IllegalArgumentException("Invalid sound: " + value);
            }
            return sound;
        }
    }

    public void play(Player player) {
        if (enabled)
            player.playSound(player.getLocation(), sound, volume, pitch);
    }

    public void play(List<Player> players) {
        if (enabled)
            players.forEach(player -> player.playSound(player.getLocation(), sound, volume, pitch));
    }

    public void play(Player player, Location location) {
        if (enabled)
            player.playSound(location, sound, volume, pitch);
    }

    public void play(List<Player> players, Location location) {
        if (enabled)
            players.forEach(player -> player.playSound(location, sound, volume, pitch));
    }

}
