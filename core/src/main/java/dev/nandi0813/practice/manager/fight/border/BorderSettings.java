package dev.nandi0813.practice.manager.fight.border;

import dev.nandi0813.practice.manager.backend.ConfigManager;
import lombok.Getter;
import org.bukkit.configuration.ConfigurationSection;

@Getter
public class BorderSettings {

    public static final int MIN_START_DELAY = 0;
    public static final int MAX_START_DELAY = 3600;
    public static final int MIN_SHRINK_DURATION = 1;
    public static final int MAX_SHRINK_DURATION = 3600;
    public static final int MIN_FINAL_SIZE = 1;
    public static final int MAX_FINAL_SIZE = 1000;
    public static final double MIN_DAMAGE = 0.5;
    public static final double MAX_DAMAGE = 40.0;
    public static final int MIN_DAMAGE_INTERVAL = 1;
    public static final int MAX_DAMAGE_INTERVAL = 30;

    private boolean enabled = false;
    private int startDelay = ConfigManager.getInt("SHRINKING-BORDER.DEFAULTS.START-DELAY", 120);
    private int shrinkDuration = ConfigManager.getInt("SHRINKING-BORDER.DEFAULTS.SHRINK-DURATION", 120);
    private int finalSize = ConfigManager.getInt("SHRINKING-BORDER.DEFAULTS.FINAL-SIZE", 10);
    private double damage = ConfigManager.getDouble("SHRINKING-BORDER.DEFAULTS.DAMAGE", 1.0);
    private int damageInterval = ConfigManager.getInt("SHRINKING-BORDER.DEFAULTS.DAMAGE-INTERVAL", 1);

    public BorderSettings() {
        setStartDelay(startDelay);
        setShrinkDuration(shrinkDuration);
        setFinalSize(finalSize);
        setDamage(damage);
        setDamageInterval(damageInterval);
    }

    public BorderSettings(BorderSettings other) {
        this.enabled = other.enabled;
        this.startDelay = other.startDelay;
        this.shrinkDuration = other.shrinkDuration;
        this.finalSize = other.finalSize;
        this.damage = other.damage;
        this.damageInterval = other.damageInterval;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public void setStartDelay(int startDelay) {
        this.startDelay = Math.clamp(startDelay, MIN_START_DELAY, MAX_START_DELAY);
    }

    public void setShrinkDuration(int shrinkDuration) {
        this.shrinkDuration = Math.clamp(shrinkDuration, MIN_SHRINK_DURATION, MAX_SHRINK_DURATION);
    }

    public void setFinalSize(int finalSize) {
        this.finalSize = Math.clamp(finalSize, MIN_FINAL_SIZE, MAX_FINAL_SIZE);
    }

    public void setDamage(double damage) {
        this.damage = Math.clamp(damage, MIN_DAMAGE, MAX_DAMAGE);
    }

    public void setDamageInterval(int damageInterval) {
        this.damageInterval = Math.clamp(damageInterval, MIN_DAMAGE_INTERVAL, MAX_DAMAGE_INTERVAL);
    }

    public static boolean isGloballyEnabled() {
        return ConfigManager.getBoolean("SHRINKING-BORDER.ENABLED", true);
    }

    public void save(ConfigurationSection config, String path) {
        config.set(path + ".enabled", enabled);
        config.set(path + ".start-delay", startDelay);
        config.set(path + ".shrink-duration", shrinkDuration);
        config.set(path + ".final-size", finalSize);
        config.set(path + ".damage", damage);
        config.set(path + ".damage-interval", damageInterval);
    }

    public void load(ConfigurationSection config, String path) {
        setEnabled(config.getBoolean(path + ".enabled", false));
        setStartDelay(config.getInt(path + ".start-delay", startDelay));
        setShrinkDuration(config.getInt(path + ".shrink-duration", shrinkDuration));
        setFinalSize(config.getInt(path + ".final-size", finalSize));
        setDamage(config.getDouble(path + ".damage", damage));
        setDamageInterval(config.getInt(path + ".damage-interval", damageInterval));
    }
}
