package dev.nandi0813.practice.manager.duel;

import dev.nandi0813.practice.manager.backend.ConfigManager;
import dev.nandi0813.practice.manager.fight.border.BorderSettings;
import dev.nandi0813.practice.manager.fight.match.enums.MatchType;
import dev.nandi0813.practice.manager.gui.setup.ladder.laddersettings.Settings.SettingType;
import dev.nandi0813.practice.manager.ladder.abstraction.Ladder;
import dev.nandi0813.practice.manager.ladder.abstraction.interfaces.BlockReturnDelay;
import dev.nandi0813.practice.manager.ladder.abstraction.interfaces.RespawnableLadder;
import dev.nandi0813.practice.manager.ladder.abstraction.interfaces.TempBuild;
import dev.nandi0813.practice.manager.ladder.enums.LadderType;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import org.jetbrains.annotations.Nullable;

@Getter
public enum DuelSettingType {
    // Environment & Visuals
    MATCH_TIME("MATCH-TIME"),
    WEATHER("WEATHER"),
    LOCATOR_BAR("LOCATOR-BAR"),
    HEALTH_INDICATOR("HEALTH-INDICATOR"),

    // Combat & Survival
    NATURAL_REGEN("NATURAL-REGEN"),
    HUNGER_LOSS("HUNGER-LOSS"),
    STARTING_SATURATION("STARTING-SATURATION"),
    HEARTS("HEARTS"),
    FALL_DAMAGE("FALL-DAMAGE"),
    DAMAGE_INCREASE("DAMAGE-INCREASE"),
    HIT_DELAY("HIT-DELAY"),
    DAMAGE_TICKS("DAMAGE-TICKS"),
    WIND_CHARGE_RESET("WIND-CHARGE-RESET"),
    REMOVE_EMPTY_BOTTLES("REMOVE-EMPTY-BOTTLES"),
    SIPHON("SIPHON"),
    GAMEMODE("GAMEMODE"),

    // Items & World Rules
    CRAFTING("CRAFTING"),
    ITEM_DROPS("ITEM-DROPS"),
    DEATH_DROPS("DEATH-DROPS"),
    EXPLOSIVE_BEDS("EXPLOSIVE-BEDS"),
    TNT_AUTO_IGNITE("TNT-AUTO-IGNITE"),
    RESET_BUILD_AFTER_ROUND("RESET-BUILD-AFTER-ROUND"),
    PROTECT_ARENA_BLOCKS("PROTECT-ARENA-BLOCKS"),
    EXPLOSION_BREAK_BLOCKS("EXPLOSION-BREAK-BLOCKS"),
    BLOCK_DROP_ITEMS("BLOCK-DROP-ITEMS"),

    // Match Flow & Border
    START_COUNTDOWN("START-COUNTDOWN"),
    GLOW_TIME("GLOW-TIME"),
    WORLD_BORDER_TIME("WORLD-BORDER-TIME"),
    FINAL_BORDER_SIZE("FINAL-BORDER-SIZE");

    private final String configKey;

    DuelSettingType(String configKey) {
        this.configKey = configKey;
    }

    /**
     * Returns whether this setting logically makes sense for the given ladder and match type.
     * Build-only settings are hidden on non-build ladders, health/damage settings are hidden on
     * zero-damage ladders (Sumo, Boxing, Spleef, etc.), Gamemode is hidden on build ladders,
     * and Siphon is only shown when a kill does not immediately end the round.
     */
    public boolean isApplicable(@Nullable Ladder ladder, @Nullable MatchType matchType) {
        if (ladder == null || matchType == MatchType.BOT) return false;

        LadderType type = ladder.getType();
        if (type == null) return false;

        boolean zeroDamage = isZeroDamage(type);
        boolean build = ladder.isBuild();

        return switch (this) {
            case MATCH_TIME, WEATHER, LOCATOR_BAR, START_COUNTDOWN -> true;

            case HEALTH_INDICATOR,
                    NATURAL_REGEN,
                    HUNGER_LOSS,
                    STARTING_SATURATION,
                    HEARTS,
                    FALL_DAMAGE,
                    DAMAGE_INCREASE,
                    REMOVE_EMPTY_BOTTLES,
                    CRAFTING -> !zeroDamage;

            case HIT_DELAY -> hasSetting(type, SettingType.HIT_DELAY) && type != LadderType.SPLEEF;
            case DAMAGE_TICKS -> type != LadderType.SPLEEF;
            case WIND_CHARGE_RESET -> hasSetting(type, SettingType.WIND_CHARGE_RESET) && !zeroDamage;
            case SIPHON ->
                !zeroDamage
                        && (ladder instanceof RespawnableLadder || (matchType != null && matchType != MatchType.DUEL));
            case GAMEMODE -> !build;

            case ITEM_DROPS -> type != LadderType.SUMO && type != LadderType.BOXING && type != LadderType.SPLEEF;
            case DEATH_DROPS -> hasSetting(type, SettingType.DROP_INVENTORY) && !zeroDamage;

            case EXPLOSIVE_BEDS -> build && !zeroDamage && hasSetting(type, SettingType.BED_EXPLODE) && !type.isBed();
            case TNT_AUTO_IGNITE -> build && !zeroDamage && hasSetting(type, SettingType.TNT_AUTO_IGNITE);
            case RESET_BUILD_AFTER_ROUND -> build && !isTempOrSpecialBuild(ladder) && !isObjectiveBuildMinigame(type);
            case PROTECT_ARENA_BLOCKS ->
                build
                        && !isTempOrSpecialBuild(ladder)
                        && !isObjectiveBuildMinigame(type)
                        && type != LadderType.BRIDGES
                        && hasSetting(type, SettingType.BREAK_ALL_BLOCKS);
            case EXPLOSION_BREAK_BLOCKS ->
                build
                        && !isTempOrSpecialBuild(ladder)
                        && type != LadderType.FIREBALL_FIGHT
                        && hasSetting(type, SettingType.BREAK_ALL_BLOCKS);
            case BLOCK_DROP_ITEMS -> build && !isTempOrSpecialBuild(ladder);

            case GLOW_TIME -> type != LadderType.SUMO && type != LadderType.BOXING;
            case WORLD_BORDER_TIME, FINAL_BORDER_SIZE ->
                isBorderGloballyEnabled() && hasSetting(type, SettingType.SHRINKING_BORDER);
        };
    }

    public boolean isEnabledInConfig() {
        try {
            if (ConfigManager.getConfig() == null) return true;
            return ConfigManager.getBoolean("MATCH-SETTINGS.DUEL.SETTINGS.ALLOWED-SETTINGS." + configKey, true);
        } catch (Throwable ignored) {
            return true;
        }
    }

    public static List<DuelSettingType> applicableSettings(@Nullable Ladder ladder, @Nullable MatchType matchType) {
        List<DuelSettingType> result = new ArrayList<>();
        for (DuelSettingType setting : values()) {
            if (setting.isEnabledInConfig() && setting.isApplicable(ladder, matchType)) {
                result.add(setting);
            }
        }
        return result;
    }

    private static boolean hasSetting(LadderType type, SettingType setting) {
        return type.getSettingTypes().contains(setting);
    }

    private static boolean isZeroDamage(LadderType type) {
        return switch (type) {
            case SUMO, TNT_SUMO, BOXING, SPLEEF, MLG_RUSH, PEARL_FIGHT, BATTLE_RUSH -> true;
            default -> false;
        };
    }

    private static boolean isTempOrSpecialBuild(Ladder ladder) {
        return ladder instanceof TempBuild
                || ladder instanceof BlockReturnDelay
                || ladder.getType() == LadderType.SPLEEF;
    }

    private static boolean isObjectiveBuildMinigame(LadderType type) {
        return switch (type) {
            case SKYWARS, BEDWARS, FIREBALL_FIGHT, PILLARS, GHAST_PVP -> true;
            default -> false;
        };
    }

    private static boolean isBorderGloballyEnabled() {
        try {
            if (ConfigManager.getConfig() == null) return true;
            return BorderSettings.isGloballyEnabled();
        } catch (Throwable ignored) {
            return true;
        }
    }
}
