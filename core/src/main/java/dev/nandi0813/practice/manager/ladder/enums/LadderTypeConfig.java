package dev.nandi0813.practice.manager.ladder.enums;

import dev.nandi0813.practice.manager.gui.setup.ladder.laddersettings.Settings.SettingType;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import lombok.Getter;
import org.bukkit.Material;

/**
 * Builder class for creating LadderType configurations in a more readable and maintainable way.
 * Provides a fluent API for defining ladder properties.
 */
@Getter
public class LadderTypeConfig {

    private final String nameKey;
    private final Material icon;
    private final String descriptionKey;
    private final Class<?> classInstance;

    private boolean build = false;
    private boolean isPartyFFASupported = true;
    private boolean teamModesSupported = true;
    private boolean hasBed = false;
    private boolean hasPortal = false;

    private final List<SettingType> settingTypes = new ArrayList<>();

    private LadderTypeConfig(String nameKey, Material icon, String descriptionKey, Class<?> classInstance) {
        this.nameKey = nameKey;
        this.icon = icon;
        this.descriptionKey = descriptionKey;
        this.classInstance = classInstance;
        // Legacy combat options and duel settings toggle apply to every ladder type.
        settingTypes.add(SettingType.LEGACY_PEARL_VELOCITY);
        settingTypes.add(SettingType.LEGACY_BLAST_PROTECTION);
        settingTypes.add(SettingType.DUEL_SETTINGS);
    }

    /**
     * Creates a new ladder type configuration builder.
     *
     * @param nameKey        Language key for the ladder name
     * @param icon           Material icon for the ladder
     * @param descriptionKey Language key for the ladder description
     * @param classInstance  The ladder implementation class
     * @return A new builder instance
     */
    public static LadderTypeConfig builder(
            String nameKey, Material icon, String descriptionKey, Class<?> classInstance) {
        return new LadderTypeConfig(nameKey, icon, descriptionKey, classInstance);
    }

    /**
     * Marks this ladder as requiring build mechanics.
     */
    public LadderTypeConfig withBuild() {
        this.build = true;
        return this;
    }

    /**
     * Marks this ladder as not supporting Party FFA mode.
     */
    public LadderTypeConfig noPartyFFA() {
        this.isPartyFFASupported = false;
        return this;
    }

    /**
     * Marks this ladder as not supporting Party Split and Party vs Party.
     */
    public LadderTypeConfig soloModesOnly() {
        this.teamModesSupported = false;
        return this;
    }

    /**
     * Marks this ladder as using bed mechanics (like BedWars).
     */
    public LadderTypeConfig withBed() {
        this.hasBed = true;
        return this;
    }

    /**
     * Marks this ladder as using portal mechanics (like Bridges, BattleRush).
     */
    public LadderTypeConfig withPortal() {
        this.hasPortal = true;
        return this;
    }

    /**
     * Adds a single setting type to this ladder.
     */
    public LadderTypeConfig withSetting(SettingType setting) {
        this.settingTypes.add(setting);
        return this;
    }

    /**
     * Adds multiple setting types to this ladder.
     */
    public LadderTypeConfig withSettings(SettingType... settings) {
        this.settingTypes.addAll(Arrays.asList(settings));
        return this;
    }

    public LadderTypeConfig withRegenSettings() {
        return withSettings(
                SettingType.HUNGER,
                SettingType.REGENERATION,
                SettingType.HEALTH_BELOW_NAME,
                SettingType.GOLDEN_APPLE_COOLDOWN);
    }
    /**
     * Adds common settings that most ladders use.
     * Includes: EDITABLE, HIT_DELAY, HUNGER, KNOCKBACK, WEIGHT_CLASS,
     * REGENERATION, ROUNDS, MAX_DURATION, START_COUNTDOWN, HEALTH_BELOW_NAME
     */
    public LadderTypeConfig withCommonSettings() {
        return withSettings(
                SettingType.EDITABLE,
                SettingType.HIT_DELAY,
                SettingType.KNOCKBACK,
                SettingType.WEIGHT_CLASS,
                SettingType.ROUNDS,
                SettingType.HEARTS,
                SettingType.MAX_DURATION,
                SettingType.START_COUNTDOWN,
                SettingType.DROP_INVENTORY,
                SettingType.ROUND_END_DELAY,
                SettingType.ROUND_STATUS_TITLES,
                SettingType.COUNTDOWN_TITLES,
                SettingType.PULL_PLAYERS_WITH_ROD,
                SettingType.ITEM_PICKUP);
    }

    /**
     * Adds item cooldown settings (ender pearl, firework rocket and wind charge).
     */
    public LadderTypeConfig withPearlSettings() {
        return withSettings(
                SettingType.ENDER_PEARL_COOLDOWN,
                SettingType.FIREWORK_ROCKET_COOLDOWN,
                SettingType.WIND_CHARGE_COOLDOWN,
                SettingType.WIND_CHARGE_RESET);
    }

    /**
     * Adds team-based settings.
     */
    public LadderTypeConfig withTeamSettings() {
        return withSettings(SettingType.MULTI_ROUND_START_COUNTDOWN);
    }

    /**
     * Adds respawn-related settings for ladders that support respawning.
     */
    public LadderTypeConfig withRespawnSettings() {
        return withSettings(SettingType.RESPAWN_TIME, SettingType.MULTI_ROUND_START_COUNTDOWN);
    }

    /**
     * Adds build-related settings (TNT, block breaking, beds, crafting).
     */
    public LadderTypeConfig withBuildSettings() {
        return withSettings(
                SettingType.TNT_FUSE_TIME,
                SettingType.TNT_AUTO_IGNITE,
                SettingType.BREAK_ALL_BLOCKS,
                SettingType.BED_EXPLODE,
                SettingType.CRAFTING);
    }

    /**
     * Adds movement-related settings.
     */
    public LadderTypeConfig withMovementSettings() {
        return withSetting(SettingType.START_MOVING);
    }
}
