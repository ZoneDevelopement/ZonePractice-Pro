package dev.nandi0813.practice.manager.gui.setup.ladder.laddersettings.Settings;

import dev.nandi0813.practice.manager.gui.GUIType;
import dev.nandi0813.practice.manager.ladder.enums.LadderType;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import org.jetbrains.annotations.Nullable;

@Getter
public enum SettingCategory {
    COOLDOWNS(
            "COOLDOWNS",
            GUIType.Ladder_Settings_Cooldowns,
            List.of(
                    SettingType.ENDER_PEARL_COOLDOWN,
                    SettingType.GOLDEN_APPLE_COOLDOWN,
                    SettingType.WIND_CHARGE_COOLDOWN,
                    SettingType.FIREBALL_COOLDOWN,
                    SettingType.FIREWORK_ROCKET_COOLDOWN)),
    ROUNDS_TIMING(
            "ROUNDS-TIMING",
            GUIType.Ladder_Settings_RoundsTiming,
            List.of(
                    SettingType.ROUNDS,
                    SettingType.START_COUNTDOWN,
                    SettingType.MULTI_ROUND_START_COUNTDOWN,
                    SettingType.START_MOVING,
                    SettingType.ROUND_END_DELAY,
                    SettingType.MAX_DURATION,
                    SettingType.COUNTDOWN_TITLES,
                    SettingType.ROUND_STATUS_TITLES)),
    HEALTH_COMBAT(
            "HEALTH-COMBAT",
            GUIType.Ladder_Settings_HealthCombat,
            List.of(
                    SettingType.HEARTS,
                    SettingType.REGENERATION,
                    SettingType.HUNGER,
                    SettingType.HIT_DELAY,
                    SettingType.KNOCKBACK,
                    SettingType.HEALTH_BELOW_NAME,
                    SettingType.PULL_PLAYERS_WITH_ROD,
                    SettingType.LEGACY_PEARL_VELOCITY,
                    SettingType.LEGACY_BLAST_PROTECTION,
                    SettingType.BED_EXPLODE,
                    SettingType.WIND_CHARGE_RESET)),
    BUILDING(
            "BUILDING",
            GUIType.Ladder_Settings_Building,
            List.of(
                    SettingType.TNT_FUSE_TIME,
                    SettingType.TNT_AUTO_IGNITE,
                    SettingType.BREAK_ALL_BLOCKS,
                    SettingType.BLOCK_RETURN_DELAY,
                    SettingType.TEMP_BUILD_RETURN_DELAY,
                    SettingType.RESET_BUILD_AFTER_ROUND,
                    SettingType.FIREBALL_BLOCK_DESTROY,
                    SettingType.CREEPER_EXPLOSION_DELAY)),
    PILLARS(
            "PILLARS",
            GUIType.Ladder_Settings_Pillars,
            List.of(
                    SettingType.PILLARS_ITEM_INTERVAL,
                    SettingType.PILLARS_ITEMS_PER_DROP,
                    SettingType.PILLARS_EVERYTHING_MODE,
                    SettingType.PILLARS_ITEMS,
                    SettingType.PILLARS_FALL_DAMAGE,
                    SettingType.PILLARS_CRAFTING));

    private final String configKey;
    private final GUIType guiType;
    private final List<SettingType> settingTypes;

    SettingCategory(String configKey, GUIType guiType, List<SettingType> settingTypes) {
        this.configKey = configKey;
        this.guiType = guiType;
        this.settingTypes = settingTypes;
    }

    /** The settings of this category the ladder type has, in category order. */
    public List<SettingType> getPresentSettings(LadderType ladderType) {
        List<SettingType> present = new ArrayList<>();
        for (SettingType settingType : settingTypes)
            if (ladderType.getSettingTypes().contains(settingType)) present.add(settingType);
        return present;
    }

    /** A category gets its own menu only with at least two settings; a single one stays on the main menu. */
    public boolean isShown(LadderType ladderType) {
        return getPresentSettings(ladderType).size() >= 2;
    }

    public static @Nullable SettingCategory of(SettingType settingType) {
        for (SettingCategory category : values()) if (category.settingTypes.contains(settingType)) return category;
        return null;
    }
}
