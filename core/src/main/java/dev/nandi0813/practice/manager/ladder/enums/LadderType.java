package dev.nandi0813.practice.manager.ladder.enums;

import dev.nandi0813.practice.manager.backend.LanguageManager;
import dev.nandi0813.practice.manager.gui.setup.ladder.laddersettings.Settings.SettingType;
import dev.nandi0813.practice.manager.ladder.type.*;
import dev.nandi0813.practice.util.Common;
import java.util.List;
import lombok.Getter;
import org.bukkit.Material;

/**
 * Enum defining all available ladder types in the practice plugin.
 * Uses LadderTypeConfig builder for cleaner configuration.
 */
public enum LadderType {
    BASIC(LadderTypeConfig.builder(
                    "LADDER.LADDER-TYPES.BASIC.NAME",
                    Material.DIRT,
                    "LADDER.LADDER-TYPES.BASIC.DESCRIPTION",
                    Basic.class)
            .withMovementSettings()
            .withTeamSettings()
            .withRegenSettings()
            .withCommonSettings()
            .withPearlSettings()
            .withSetting(SettingType.SHRINKING_BORDER)),

    BUILD(LadderTypeConfig.builder(
                    "LADDER.LADDER-TYPES.BUILD.NAME",
                    Material.STONE_PICKAXE,
                    "LADDER.LADDER-TYPES.BUILD.DESCRIPTION",
                    Build.class)
            .withBuild()
            .withMovementSettings()
            .withTeamSettings()
            .withRegenSettings()
            .withCommonSettings()
            .withPearlSettings()
            .withBuildSettings()
            .withSetting(SettingType.SHRINKING_BORDER)),

    SUMO(LadderTypeConfig.builder(
                    "LADDER.LADDER-TYPES.SUMO.NAME", Material.STICK, "LADDER.LADDER-TYPES.SUMO.DESCRIPTION", Sumo.class)
            .withTeamSettings()
            .withCommonSettings()
            .withPearlSettings()),

    TNT_SUMO(LadderTypeConfig.builder(
                    "LADDER.LADDER-TYPES.TNT-SUMO.NAME",
                    Material.TNT,
                    "LADDER.LADDER-TYPES.TNT-SUMO.DESCRIPTION",
                    TntSumo.class)
            .withBuild()
            .withTeamSettings()
            .withCommonSettings()
            .withPearlSettings()
            .withSetting(SettingType.TEMP_BUILD_RETURN_DELAY)),

    BOXING(LadderTypeConfig.builder(
                    "LADDER.LADDER-TYPES.BOXING.NAME",
                    Material.DIAMOND_CHESTPLATE,
                    "LADDER.LADDER-TYPES.BOXING.DESCRIPTION",
                    Boxing.class)
            .withMovementSettings()
            .withTeamSettings()
            .withCommonSettings()
            .withPearlSettings()
            .withSetting(SettingType.BOXING_HITS)),

    PEARL_FIGHT(LadderTypeConfig.builder(
                    "LADDER.LADDER-TYPES.PEARL-FIGHT.NAME",
                    Material.ENDER_PEARL,
                    "LADDER.LADDER-TYPES.PEARL-FIGHT.DESCRIPTION",
                    PearlFight.class)
            .withBuild()
            .withMovementSettings()
            .withCommonSettings()
            .withPearlSettings()
            .withSettings(
                    SettingType.GOLDEN_APPLE_COOLDOWN,
                    SettingType.TEMP_BUILD_RETURN_DELAY,
                    SettingType.MULTI_ROUND_START_COUNTDOWN)
            .withBuildSettings()),

    SPLEEF(LadderTypeConfig.builder(
                    "LADDER.LADDER-TYPES.SPLEEF.NAME",
                    Material.IRON_SHOVEL,
                    "LADDER.LADDER-TYPES.SPLEEF.DESCRIPTION",
                    Spleef.class)
            .withBuild()
            .withMovementSettings()
            .withSettings(
                    SettingType.REGENERATION,
                    SettingType.HUNGER,
                    SettingType.MULTI_ROUND_START_COUNTDOWN,
                    SettingType.HIT_DELAY,
                    SettingType.KNOCKBACK,
                    SettingType.WEIGHT_CLASS,
                    SettingType.ROUNDS,
                    SettingType.HEARTS,
                    SettingType.MAX_DURATION,
                    SettingType.START_COUNTDOWN,
                    SettingType.ELYTRA_START_DELAY,
                    SettingType.SPLEEF_SNOWBALL_MODE,
                    SettingType.ROUND_END_DELAY,
                    SettingType.COUNTDOWN_TITLES,
                    SettingType.ROUND_STATUS_TITLES)),

    SKYWARS(LadderTypeConfig.builder(
                    "LADDER.LADDER-TYPES.SKYWARS.NAME",
                    Material.ENDER_EYE,
                    "LADDER.LADDER-TYPES.SKYWARS.DESCRIPTION",
                    SkyWars.class)
            .withBuild()
            .withTeamSettings()
            .withRegenSettings()
            .withCommonSettings()
            .withPearlSettings()
            .withBuildSettings()
            .withSetting(SettingType.SKYWARS_LOOT)
            .withSetting(SettingType.SKYWARS_FILL_CHESTS)
            .withSetting(SettingType.SHRINKING_BORDER)),

    BEDWARS(LadderTypeConfig.builder(
                    "LADDER.LADDER-TYPES.BEDWARS.NAME",
                    Material.RED_BED,
                    "LADDER.LADDER-TYPES.BEDWARS.DESCRIPTION",
                    BedWars.class)
            .withBuild()
            .withBed()
            .noPartyFFA()
            .withRespawnSettings()
            .withRegenSettings()
            .withCommonSettings()
            .withPearlSettings()
            .withBuildSettings()),

    FIREBALL_FIGHT(LadderTypeConfig.builder(
                    "LADDER.LADDER-TYPES.FIREBALL-FIGHT.NAME",
                    Material.FIRE_CHARGE,
                    "LADDER.LADDER-TYPES.FIREBALL-FIGHT.DESCRIPTION",
                    FireballFight.class)
            .withBuild()
            .withBed()
            .noPartyFFA()
            .withRespawnSettings()
            .withRegenSettings()
            .withRegenSettings()
            .withCommonSettings()
            .withPearlSettings()
            .withBuildSettings()
            .withSetting(SettingType.FIREBALL_COOLDOWN)
            .withSetting(SettingType.FIREBALL_BLOCK_DESTROY)),

    MLG_RUSH(LadderTypeConfig.builder(
                    "LADDER.LADDER-TYPES.MLG-RUSH.NAME",
                    Material.BLUE_TERRACOTTA,
                    "LADDER.LADDER-TYPES.MLG-RUSH.DESCRIPTION",
                    MLGRush.class)
            .withBuild()
            .withBed()
            .noPartyFFA()
            .withRespawnSettings()
            .withCommonSettings()
            .withPearlSettings()
            .withSetting(SettingType.BLOCK_RETURN_DELAY)),

    BRIDGES(LadderTypeConfig.builder(
                    "LADDER.LADDER-TYPES.BRIDGES.NAME",
                    Material.RED_TERRACOTTA,
                    "LADDER.LADDER-TYPES.BRIDGES.DESCRIPTION",
                    Bridges.class)
            .withBuild()
            .withPortal()
            .noPartyFFA()
            .withRespawnSettings()
            .withCommonSettings()
            .withPearlSettings()
            .withBuildSettings()
            .withSetting(SettingType.RESET_BUILD_AFTER_ROUND)
            .withSetting(SettingType.SHRINKING_BORDER)),

    BATTLE_RUSH(LadderTypeConfig.builder(
                    "LADDER.LADDER-TYPES.BATTLE-RUSH.NAME",
                    Material.LILY_PAD,
                    "LADDER.LADDER-TYPES.BATTLE-RUSH.DESCRIPTION",
                    BattleRush.class)
            .withBuild()
            .withPortal()
            .noPartyFFA()
            .withRespawnSettings()
            .withCommonSettings()
            .withPearlSettings()
            .withBuildSettings()
            .withSetting(SettingType.TEMP_BUILD_RETURN_DELAY)
            .withSetting(SettingType.BATTLE_RUSH_RESET_ON_VOID_DEATH)
            .withSetting(SettingType.SHRINKING_BORDER)),

    CREEPER(LadderTypeConfig.builder(
                    "LADDER.LADDER-TYPES.CREEPER.NAME",
                    Material.CREEPER_HEAD,
                    "LADDER.LADDER-TYPES.CREEPER.DESCRIPTION",
                    Creeper.class)
            .withBuild()
            .withRegenSettings()
            .withCommonSettings()
            .withPearlSettings()
            .withBuildSettings()
            .withSetting(SettingType.CREEPER_EXPLOSION_DELAY)
            .withSetting(SettingType.SHRINKING_BORDER)),

    PILLARS(LadderTypeConfig.builder(
                    "LADDER.LADDER-TYPES.PILLARS.NAME",
                    Material.BEDROCK,
                    "LADDER.LADDER-TYPES.PILLARS.DESCRIPTION",
                    Pillars.class)
            .withBuild()
            .soloModesOnly()
            .withTeamSettings()
            .withRegenSettings()
            .withCommonSettings()
            .withPearlSettings()
            .withBuildSettings()
            .withSettings(
                    SettingType.PILLARS_ITEM_INTERVAL,
                    SettingType.PILLARS_ITEMS_PER_DROP,
                    SettingType.PILLARS_EVERYTHING_MODE,
                    SettingType.PILLARS_ITEMS,
                    SettingType.PILLARS_FALL_DAMAGE,
                    SettingType.PILLARS_CRAFTING)
            .withSetting(SettingType.SHRINKING_BORDER)),

    RANDOMIZER(LadderTypeConfig.builder(
                    "LADDER.LADDER-TYPES.RANDOMIZER.NAME",
                    Material.NETHER_STAR,
                    "LADDER.LADDER-TYPES.RANDOMIZER.DESCRIPTION",
                    Randomizer.class)
            .withBuild()
            .withMovementSettings()
            .withTeamSettings()
            .withRegenSettings()
            .withSettings(
                    SettingType.HIT_DELAY,
                    SettingType.KNOCKBACK,
                    SettingType.WEIGHT_CLASS,
                    SettingType.ROUNDS,
                    SettingType.HEARTS,
                    SettingType.MAX_DURATION,
                    SettingType.START_COUNTDOWN,
                    SettingType.ELYTRA_START_DELAY,
                    SettingType.DROP_INVENTORY,
                    SettingType.ROUND_END_DELAY,
                    SettingType.ROUND_STATUS_TITLES,
                    SettingType.COUNTDOWN_TITLES,
                    SettingType.PULL_PLAYERS_WITH_ROD,
                    SettingType.ITEM_PICKUP)
            .withPearlSettings()
            .withBuildSettings()
            .withSettings(SettingType.RANDOMIZER_SHARED_KIT, SettingType.RANDOMIZER_POOL)
            .withSetting(SettingType.SHRINKING_BORDER)),

    GHAST_PVP(LadderTypeConfig.builder(
                    "LADDER.LADDER-TYPES.GHAST-PVP.NAME",
                    Material.GHAST_TEAR,
                    "LADDER.LADDER-TYPES.GHAST-PVP.DESCRIPTION",
                    GhastPvp.class)
            .withBuild()
            .noPartyFFA()
            .withSetting(SettingType.MULTI_ROUND_START_COUNTDOWN)
            .withRegenSettings()
            .withCommonSettings()
            .withPearlSettings()
            .withBuildSettings());

    private final String name;
    private final List<String> description;

    @Getter
    private final Material icon;

    @Getter
    private final boolean build;

    @Getter
    private final boolean isPartyFFASupported;

    @Getter
    private final boolean teamModesSupported;

    @Getter
    private final Class<?> classInstance;

    @Getter
    private final List<SettingType> settingTypes;

    @Getter
    private final boolean bed;

    @Getter
    private final boolean portal;

    LadderType(LadderTypeConfig config) {
        this.name = LanguageManager.getString(config.getNameKey());
        this.icon = config.getIcon();
        this.build = config.isBuild();
        this.isPartyFFASupported = config.isPartyFFASupported();
        this.teamModesSupported = config.isTeamModesSupported();
        this.description = LanguageManager.getList(config.getDescriptionKey());
        this.classInstance = config.getClassInstance();
        this.settingTypes = config.getSettingTypes();
        this.bed = config.isHasBed();
        this.portal = config.isHasPortal();
    }

    public String getName() {
        return Common.mmToNormal(this.name);
    }

    public List<String> getDescription() {
        return Common.mmToNormal(this.description);
    }
}
