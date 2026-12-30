package dev.nandi0813.practice.manager.duel;

import dev.nandi0813.practice.manager.arena.arenas.Arena;
import dev.nandi0813.practice.manager.arena.arenas.interfaces.NormalArena;
import dev.nandi0813.practice.manager.arena.environment.ArenaTime;
import dev.nandi0813.practice.manager.arena.environment.ArenaWeather;
import dev.nandi0813.practice.manager.backend.ConfigManager;
import dev.nandi0813.practice.manager.fight.border.BorderSettings;
import dev.nandi0813.practice.manager.fight.match.enums.MatchType;
import dev.nandi0813.practice.manager.ladder.abstraction.Ladder;
import dev.nandi0813.practice.manager.ladder.enums.LadderType;
import dev.nandi0813.practice.manager.ladder.type.Pillars;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import lombok.Getter;
import org.bukkit.GameMode;
import org.jetbrains.annotations.Nullable;

/**
 * Per-match setting overrides configured before a duel or party match starts.
 * Any {@code null} field falls back to the selected ladder, arena, or server config default.
 */
@Getter
public class DuelSettings {

    public static final int MIN_SATURATION = 0;
    public static final int MAX_SATURATION = 20;
    public static final int MIN_HEARTS = 1;
    public static final int MAX_HEARTS = 20;
    public static final int MIN_DAMAGE_INCREASE = 0;
    public static final int MAX_DAMAGE_INCREASE = 33;
    public static final double MIN_HIT_DELAY = 0.0;
    public static final double MAX_HIT_DELAY = 3.0;
    public static final int MIN_DAMAGE_TICKS = 0;
    public static final int MAX_DAMAGE_TICKS = 20;
    public static final int DEFAULT_DAMAGE_TICKS = 20;
    public static final int MIN_START_COUNTDOWN = 0;
    public static final int MAX_START_COUNTDOWN = 10;
    public static final int MIN_GLOW_TIME = 0;
    public static final int MAX_GLOW_TIME = 600;
    public static final int MIN_BORDER_TIME = 0;
    public static final int MAX_BORDER_TIME = 600;
    public static final int MIN_BORDER_SIZE = 5;
    public static final int MAX_BORDER_SIZE = 200;

    @Nullable
    private ArenaTime matchTime;

    @Nullable
    private ArenaWeather weather;

    @Nullable
    private Boolean locatorBar;

    @Nullable
    private Boolean healthIndicator;

    @Nullable
    private Boolean naturalRegen;

    @Nullable
    private Boolean hungerLoss;

    @Nullable
    private Integer startingSaturation;

    @Nullable
    private Integer hearts;

    @Nullable
    private Boolean fallDamage;

    @Nullable
    private Integer damageIncrease;

    @Nullable
    private Double hitDelay;

    @Nullable
    private Integer damageTicks;

    @Nullable
    private Boolean windChargeReset;

    @Nullable
    private Boolean removeEmptyBottles;

    @Nullable
    private Boolean siphon;

    @Nullable
    private GameMode gameMode;

    @Nullable
    private Boolean crafting;

    @Nullable
    private Boolean itemDrops;

    @Nullable
    private Boolean deathDrops;

    @Nullable
    private Boolean explosiveBeds;

    @Nullable
    private Boolean tntAutoIgnite;

    @Nullable
    private Boolean resetBuildAfterRound;

    @Nullable
    private Boolean protectArenaBlocks;

    @Nullable
    private Boolean explosionBreakBlocks;

    @Nullable
    private Boolean blockDropItems;

    @Nullable
    private Integer startCountdown;

    @Nullable
    private Integer glowTime;

    @Nullable
    private Integer worldBorderTime;

    @Nullable
    private Integer finalBorderSize;

    public static DuelSettings empty() {
        return new DuelSettings();
    }

    public DuelSettings copy() {
        DuelSettings copy = new DuelSettings();
        copy.matchTime = this.matchTime;
        copy.weather = this.weather;
        copy.locatorBar = this.locatorBar;
        copy.healthIndicator = this.healthIndicator;
        copy.naturalRegen = this.naturalRegen;
        copy.hungerLoss = this.hungerLoss;
        copy.startingSaturation = this.startingSaturation;
        copy.hearts = this.hearts;
        copy.fallDamage = this.fallDamage;
        copy.damageIncrease = this.damageIncrease;
        copy.hitDelay = this.hitDelay;
        copy.damageTicks = this.damageTicks;
        copy.windChargeReset = this.windChargeReset;
        copy.removeEmptyBottles = this.removeEmptyBottles;
        copy.siphon = this.siphon;
        copy.gameMode = this.gameMode;
        copy.crafting = this.crafting;
        copy.itemDrops = this.itemDrops;
        copy.deathDrops = this.deathDrops;
        copy.explosiveBeds = this.explosiveBeds;
        copy.tntAutoIgnite = this.tntAutoIgnite;
        copy.resetBuildAfterRound = this.resetBuildAfterRound;
        copy.protectArenaBlocks = this.protectArenaBlocks;
        copy.explosionBreakBlocks = this.explosionBreakBlocks;
        copy.blockDropItems = this.blockDropItems;
        copy.startCountdown = this.startCountdown;
        copy.glowTime = this.glowTime;
        copy.worldBorderTime = this.worldBorderTime;
        copy.finalBorderSize = this.finalBorderSize;
        return copy;
    }

    public void reset() {
        for (DuelSettingType type : DuelSettingType.values()) {
            reset(type);
        }
    }

    public void reset(DuelSettingType type) {
        switch (type) {
            case MATCH_TIME -> matchTime = null;
            case WEATHER -> weather = null;
            case LOCATOR_BAR -> locatorBar = null;
            case HEALTH_INDICATOR -> healthIndicator = null;
            case NATURAL_REGEN -> naturalRegen = null;
            case HUNGER_LOSS -> hungerLoss = null;
            case STARTING_SATURATION -> startingSaturation = null;
            case HEARTS -> hearts = null;
            case FALL_DAMAGE -> fallDamage = null;
            case DAMAGE_INCREASE -> damageIncrease = null;
            case HIT_DELAY -> hitDelay = null;
            case DAMAGE_TICKS -> damageTicks = null;
            case WIND_CHARGE_RESET -> windChargeReset = null;
            case REMOVE_EMPTY_BOTTLES -> removeEmptyBottles = null;
            case SIPHON -> siphon = null;
            case GAMEMODE -> gameMode = null;
            case CRAFTING -> crafting = null;
            case ITEM_DROPS -> itemDrops = null;
            case DEATH_DROPS -> deathDrops = null;
            case EXPLOSIVE_BEDS -> explosiveBeds = null;
            case TNT_AUTO_IGNITE -> tntAutoIgnite = null;
            case RESET_BUILD_AFTER_ROUND -> resetBuildAfterRound = null;
            case PROTECT_ARENA_BLOCKS -> protectArenaBlocks = null;
            case EXPLOSION_BREAK_BLOCKS -> explosionBreakBlocks = null;
            case BLOCK_DROP_ITEMS -> blockDropItems = null;
            case START_COUNTDOWN -> startCountdown = null;
            case GLOW_TIME -> glowTime = null;
            case WORLD_BORDER_TIME -> worldBorderTime = null;
            case FINAL_BORDER_SIZE -> finalBorderSize = null;
        }
    }

    // --- Setters with clamping ---

    public void setMatchTime(@Nullable ArenaTime matchTime) {
        this.matchTime = matchTime;
    }

    public void setWeather(@Nullable ArenaWeather weather) {
        this.weather = weather;
    }

    public void setLocatorBar(@Nullable Boolean locatorBar) {
        this.locatorBar = locatorBar;
    }

    public void setHealthIndicator(@Nullable Boolean healthIndicator) {
        this.healthIndicator = healthIndicator;
    }

    public void setNaturalRegen(@Nullable Boolean naturalRegen) {
        this.naturalRegen = naturalRegen;
    }

    public void setHungerLoss(@Nullable Boolean hungerLoss) {
        this.hungerLoss = hungerLoss;
    }

    public void setStartingSaturation(@Nullable Integer startingSaturation) {
        this.startingSaturation =
                startingSaturation == null ? null : Math.clamp(startingSaturation, MIN_SATURATION, MAX_SATURATION);
    }

    public void setHearts(@Nullable Integer hearts) {
        this.hearts = hearts == null ? null : Math.clamp(hearts, MIN_HEARTS, MAX_HEARTS);
    }

    public void setFallDamage(@Nullable Boolean fallDamage) {
        this.fallDamage = fallDamage;
    }

    public void setDamageIncrease(@Nullable Integer damageIncrease) {
        this.damageIncrease =
                damageIncrease == null ? null : Math.clamp(damageIncrease, MIN_DAMAGE_INCREASE, MAX_DAMAGE_INCREASE);
    }

    public void setHitDelay(@Nullable Double hitDelay) {
        this.hitDelay =
                hitDelay == null ? null : Math.clamp(Math.round(hitDelay * 10.0) / 10.0, MIN_HIT_DELAY, MAX_HIT_DELAY);
    }

    public void setDamageTicks(@Nullable Integer damageTicks) {
        this.damageTicks = damageTicks == null ? null : Math.clamp(damageTicks, MIN_DAMAGE_TICKS, MAX_DAMAGE_TICKS);
    }

    public void setWindChargeReset(@Nullable Boolean windChargeReset) {
        this.windChargeReset = windChargeReset;
    }

    public void setRemoveEmptyBottles(@Nullable Boolean removeEmptyBottles) {
        this.removeEmptyBottles = removeEmptyBottles;
    }

    public void setSiphon(@Nullable Boolean siphon) {
        this.siphon = siphon;
    }

    public void setGameMode(@Nullable GameMode gameMode) {
        if (gameMode == null || gameMode == GameMode.SURVIVAL || gameMode == GameMode.ADVENTURE) {
            this.gameMode = gameMode;
        }
    }

    public void setCrafting(@Nullable Boolean crafting) {
        this.crafting = crafting;
    }

    public void setItemDrops(@Nullable Boolean itemDrops) {
        this.itemDrops = itemDrops;
    }

    public void setDeathDrops(@Nullable Boolean deathDrops) {
        this.deathDrops = deathDrops;
    }

    public void setExplosiveBeds(@Nullable Boolean explosiveBeds) {
        this.explosiveBeds = explosiveBeds;
    }

    public void setTntAutoIgnite(@Nullable Boolean tntAutoIgnite) {
        this.tntAutoIgnite = tntAutoIgnite;
    }

    public void setResetBuildAfterRound(@Nullable Boolean resetBuildAfterRound) {
        this.resetBuildAfterRound = resetBuildAfterRound;
    }

    public void setProtectArenaBlocks(@Nullable Boolean protectArenaBlocks) {
        this.protectArenaBlocks = protectArenaBlocks;
    }

    public void setExplosionBreakBlocks(@Nullable Boolean explosionBreakBlocks) {
        this.explosionBreakBlocks = explosionBreakBlocks;
    }

    public void setBlockDropItems(@Nullable Boolean blockDropItems) {
        this.blockDropItems = blockDropItems;
    }

    public void setStartCountdown(@Nullable Integer startCountdown) {
        this.startCountdown =
                startCountdown == null ? null : Math.clamp(startCountdown, MIN_START_COUNTDOWN, MAX_START_COUNTDOWN);
    }

    public void setGlowTime(@Nullable Integer glowTime) {
        this.glowTime = glowTime == null ? null : Math.clamp(glowTime, MIN_GLOW_TIME, MAX_GLOW_TIME);
    }

    public void setWorldBorderTime(@Nullable Integer worldBorderTime) {
        this.worldBorderTime =
                worldBorderTime == null ? null : Math.clamp(worldBorderTime, MIN_BORDER_TIME, MAX_BORDER_TIME);
    }

    public void setFinalBorderSize(@Nullable Integer finalBorderSize) {
        this.finalBorderSize =
                finalBorderSize == null ? null : Math.clamp(finalBorderSize, MIN_BORDER_SIZE, MAX_BORDER_SIZE);
    }

    // --- Default & Effective Resolvers ---

    public static boolean defaultFallDamage(Ladder ladder) {
        if (ladder instanceof Pillars pillars) return pillars.isFallDamage();
        return switch (ladder.getType()) {
            case BEDWARS, FIREBALL_FIGHT, BRIDGES, GHAST_PVP -> false;
            default -> true;
        };
    }

    public static boolean defaultCrafting(Ladder ladder) {
        return ladder.getType() == LadderType.BUILD
                || ladder.getType() == LadderType.SKYWARS
                || (ladder instanceof Pillars pillars && pillars.isCrafting());
    }

    public static boolean defaultResetBuildAfterRound(Ladder ladder) {
        return ladder.getType() == LadderType.BRIDGES ? ladder.isResetBuildAfterRound() : true;
    }

    public static boolean defaultRemoveEmptyBottles() {
        try {
            if (ConfigManager.getConfig() == null) return true;
            return ConfigManager.getBoolean("MATCH-SETTINGS.REMOVE-EMPTY-BOTTLE", true);
        } catch (Throwable ignored) {
            return true;
        }
    }

    public static int defaultWorldBorderTime(Ladder ladder) {
        BorderSettings border = ladder.getBorderSettings();
        return border != null && border.isEnabled() ? border.getShrinkDuration() : 0;
    }

    public static int defaultFinalBorderSize(Ladder ladder) {
        BorderSettings border = ladder.getBorderSettings();
        return border != null ? border.getFinalSize() : 10;
    }

    public ArenaTime resolveMatchTime(@Nullable NormalArena arena) {
        if (matchTime != null) return matchTime;
        return arena != null ? arena.getArenaTime() : ArenaTime.DEFAULT;
    }

    public ArenaWeather resolveWeather(@Nullable NormalArena arena) {
        if (weather != null) return weather;
        return arena != null ? arena.getArenaWeather() : ArenaWeather.DEFAULT;
    }

    public boolean resolveLocatorBar(@Nullable NormalArena arena) {
        if (locatorBar != null) return locatorBar;
        return arena != null && arena.isLocatorBar();
    }

    public boolean resolveHealthIndicator(Ladder ladder) {
        return healthIndicator != null ? healthIndicator : ladder.isHealthBelowName();
    }

    public boolean resolveNaturalRegen(Ladder ladder) {
        return naturalRegen != null ? naturalRegen : ladder.isRegen();
    }

    public boolean resolveHungerLoss(Ladder ladder) {
        return hungerLoss != null ? hungerLoss : ladder.isHunger();
    }

    public float resolveStartingSaturation() {
        return startingSaturation != null ? startingSaturation.floatValue() : 0.0F;
    }

    public int resolveHearts(Ladder ladder) {
        return hearts != null ? hearts : ladder.getHearts();
    }

    public boolean resolveFallDamage(Ladder ladder) {
        return fallDamage != null ? fallDamage : defaultFallDamage(ladder);
    }

    public int resolveDamageIncrease() {
        return damageIncrease != null ? damageIncrease : 0;
    }

    public double resolveHitDelay(Ladder ladder) {
        return hitDelay != null ? hitDelay : ladder.getAttackCooldownModifier();
    }

    public int resolveDamageTicks() {
        return damageTicks != null ? damageTicks : DEFAULT_DAMAGE_TICKS;
    }

    public boolean resolveWindChargeReset(Ladder ladder) {
        return windChargeReset != null ? windChargeReset : ladder.isWindChargeReset();
    }

    public boolean resolveRemoveEmptyBottles() {
        return removeEmptyBottles != null ? removeEmptyBottles : defaultRemoveEmptyBottles();
    }

    public boolean resolveSiphon(Ladder ladder, @Nullable MatchType matchType) {
        if (!DuelSettingType.SIPHON.isApplicable(ladder, matchType)) return false;
        return siphon != null && siphon;
    }

    public GameMode resolveGameMode(Ladder ladder) {
        if (ladder != null && ladder.isBuild()) return GameMode.SURVIVAL;
        return gameMode != null ? gameMode : GameMode.SURVIVAL;
    }

    public boolean resolveCrafting(Ladder ladder) {
        return crafting != null ? crafting : defaultCrafting(ladder);
    }

    public boolean resolveItemDrops() {
        return itemDrops == null || itemDrops;
    }

    public boolean resolveDeathDrops(Ladder ladder) {
        return deathDrops != null ? deathDrops : ladder.isDropInventory();
    }

    public boolean resolveExplosiveBeds(Ladder ladder) {
        return explosiveBeds != null ? explosiveBeds : ladder.isBedExplode();
    }

    public boolean resolveTntAutoIgnite(Ladder ladder) {
        return tntAutoIgnite != null ? tntAutoIgnite : ladder.isTntAutoIgnite();
    }

    public boolean resolveResetBuildAfterRound(Ladder ladder) {
        return resetBuildAfterRound != null ? resetBuildAfterRound : defaultResetBuildAfterRound(ladder);
    }

    public boolean resolveProtectArenaBlocks(Ladder ladder) {
        return protectArenaBlocks != null ? protectArenaBlocks : !ladder.isBreakAllBlocks();
    }

    public boolean resolveBreakAllBlocks(Ladder ladder) {
        return !resolveProtectArenaBlocks(ladder);
    }

    public boolean resolveExplosionBreakBlocks(Ladder ladder) {
        if (!ladder.isBuild()) return false;
        return explosionBreakBlocks == null || explosionBreakBlocks;
    }

    public boolean resolveBlockDropItems(Ladder ladder) {
        if (!ladder.isBuild()) return false;
        return blockDropItems == null || blockDropItems;
    }

    public int resolveStartCountdown(Ladder ladder) {
        return startCountdown != null ? startCountdown : ladder.getStartCountdown();
    }

    public int resolveGlowTime() {
        return glowTime != null ? glowTime : 0;
    }

    public int resolveWorldBorderTime(Ladder ladder) {
        return worldBorderTime != null ? worldBorderTime : defaultWorldBorderTime(ladder);
    }

    @Nullable
    public BorderSettings resolveBorderSettings(Ladder ladder) {
        if (!DuelSettingType.WORLD_BORDER_TIME.isApplicable(ladder, MatchType.DUEL)) return null;

        BorderSettings base = ladder.getBorderSettings();
        if (worldBorderTime == null && finalBorderSize == null) {
            return base;
        }

        BorderSettings effective = base != null ? new BorderSettings(base) : new BorderSettings();
        if (worldBorderTime != null) {
            if (worldBorderTime <= 0) {
                effective.setEnabled(false);
            } else {
                boolean wasDisabled = base == null || !base.isEnabled();
                effective.setEnabled(true);
                effective.setShrinkDuration(worldBorderTime);
                if (wasDisabled) effective.setStartDelay(0);
            }
        }
        if (finalBorderSize != null) {
            effective.setFinalSize(finalBorderSize);
        }
        return effective;
    }

    public boolean isModified(
            DuelSettingType type, Ladder ladder, @Nullable Arena arena, @Nullable MatchType matchType) {
        if (!type.isApplicable(ladder, matchType)) return false;

        return switch (type) {
            case MATCH_TIME ->
                matchTime != null && matchTime != (arena != null ? arena.getArenaTime() : ArenaTime.DEFAULT);
            case WEATHER ->
                weather != null && weather != (arena != null ? arena.getArenaWeather() : ArenaWeather.DEFAULT);
            case LOCATOR_BAR -> locatorBar != null && (arena == null || locatorBar != arena.isLocatorBar());
            case HEALTH_INDICATOR -> healthIndicator != null && healthIndicator != ladder.isHealthBelowName();
            case NATURAL_REGEN -> naturalRegen != null && naturalRegen != ladder.isRegen();
            case HUNGER_LOSS -> hungerLoss != null && hungerLoss != ladder.isHunger();
            case STARTING_SATURATION -> startingSaturation != null && startingSaturation != 0;
            case HEARTS -> hearts != null && hearts != ladder.getHearts();
            case FALL_DAMAGE -> fallDamage != null && fallDamage != defaultFallDamage(ladder);
            case DAMAGE_INCREASE -> damageIncrease != null && damageIncrease != 0;
            case HIT_DELAY -> hitDelay != null && Math.abs(hitDelay - ladder.getAttackCooldownModifier()) > 1e-6;
            case DAMAGE_TICKS -> damageTicks != null && damageTicks != DEFAULT_DAMAGE_TICKS;
            case WIND_CHARGE_RESET -> windChargeReset != null && windChargeReset != ladder.isWindChargeReset();
            case REMOVE_EMPTY_BOTTLES ->
                removeEmptyBottles != null && removeEmptyBottles != defaultRemoveEmptyBottles();
            case SIPHON -> siphon != null && siphon;
            case GAMEMODE -> gameMode != null && gameMode != GameMode.SURVIVAL;
            case CRAFTING -> crafting != null && crafting != defaultCrafting(ladder);
            case ITEM_DROPS -> itemDrops != null && !itemDrops;
            case DEATH_DROPS -> deathDrops != null && deathDrops != ladder.isDropInventory();
            case EXPLOSIVE_BEDS -> explosiveBeds != null && explosiveBeds != ladder.isBedExplode();
            case TNT_AUTO_IGNITE -> tntAutoIgnite != null && tntAutoIgnite != ladder.isTntAutoIgnite();
            case RESET_BUILD_AFTER_ROUND ->
                resetBuildAfterRound != null && resetBuildAfterRound != defaultResetBuildAfterRound(ladder);
            case PROTECT_ARENA_BLOCKS -> protectArenaBlocks != null && protectArenaBlocks != !ladder.isBreakAllBlocks();
            case EXPLOSION_BREAK_BLOCKS -> explosionBreakBlocks != null && !explosionBreakBlocks;
            case BLOCK_DROP_ITEMS -> blockDropItems != null && !blockDropItems;
            case START_COUNTDOWN -> startCountdown != null && startCountdown != ladder.getStartCountdown();
            case GLOW_TIME -> glowTime != null && glowTime > 0;
            case WORLD_BORDER_TIME ->
                worldBorderTime != null && !Objects.equals(worldBorderTime, defaultWorldBorderTime(ladder));
            case FINAL_BORDER_SIZE ->
                resolveWorldBorderTime(ladder) > 0
                        && finalBorderSize != null
                        && !Objects.equals(finalBorderSize, defaultFinalBorderSize(ladder));
        };
    }

    public List<DuelSettingType> getModifiedSettings(
            Ladder ladder, @Nullable Arena arena, @Nullable MatchType matchType) {
        List<DuelSettingType> modified = new ArrayList<>();
        for (DuelSettingType type : DuelSettingType.applicableSettings(ladder, matchType)) {
            if (isModified(type, ladder, arena, matchType)) {
                modified.add(type);
            }
        }
        return modified;
    }

    public boolean hasChanges(Ladder ladder, @Nullable Arena arena, @Nullable MatchType matchType) {
        return !getModifiedSettings(ladder, arena, matchType).isEmpty();
    }

    public String formatValue(
            DuelSettingType type, Ladder ladder, @Nullable Arena arena, @Nullable MatchType matchType) {
        return switch (type) {
            case MATCH_TIME -> formatEnum(resolveMatchTime(arena));
            case WEATHER -> formatEnum(resolveWeather(arena));
            case LOCATOR_BAR -> locatorBar == null && arena == null ? "Default" : onOff(resolveLocatorBar(arena));
            case HEALTH_INDICATOR -> onOff(resolveHealthIndicator(ladder));
            case NATURAL_REGEN -> onOff(resolveNaturalRegen(ladder));
            case HUNGER_LOSS -> onOff(resolveHungerLoss(ladder));
            case STARTING_SATURATION -> String.valueOf((int) resolveStartingSaturation());
            case HEARTS -> String.valueOf(resolveHearts(ladder));
            case FALL_DAMAGE -> onOff(resolveFallDamage(ladder));
            case DAMAGE_INCREASE -> "+" + resolveDamageIncrease() + "%";
            case HIT_DELAY -> String.format(Locale.US, "%.1f", resolveHitDelay(ladder));
            case DAMAGE_TICKS -> String.valueOf(resolveDamageTicks());
            case WIND_CHARGE_RESET -> onOff(resolveWindChargeReset(ladder));
            case REMOVE_EMPTY_BOTTLES -> onOff(resolveRemoveEmptyBottles());
            case SIPHON -> onOff(resolveSiphon(ladder, matchType));
            case GAMEMODE -> formatEnum(resolveGameMode(ladder));
            case CRAFTING -> onOff(resolveCrafting(ladder));
            case ITEM_DROPS -> onOff(resolveItemDrops());
            case DEATH_DROPS -> onOff(resolveDeathDrops(ladder));
            case EXPLOSIVE_BEDS -> onOff(resolveExplosiveBeds(ladder));
            case TNT_AUTO_IGNITE -> onOff(resolveTntAutoIgnite(ladder));
            case RESET_BUILD_AFTER_ROUND -> onOff(resolveResetBuildAfterRound(ladder));
            case PROTECT_ARENA_BLOCKS -> onOff(resolveProtectArenaBlocks(ladder));
            case EXPLOSION_BREAK_BLOCKS -> onOff(resolveExplosionBreakBlocks(ladder));
            case BLOCK_DROP_ITEMS -> onOff(resolveBlockDropItems(ladder));
            case START_COUNTDOWN -> resolveStartCountdown(ladder) + "s";
            case GLOW_TIME -> resolveGlowTime() <= 0 ? "Off" : resolveGlowTime() + "s";
            case WORLD_BORDER_TIME -> {
                int time = resolveWorldBorderTime(ladder);
                yield time <= 0 ? "Off" : time + "s";
            }
            case FINAL_BORDER_SIZE ->
                (finalBorderSize != null ? finalBorderSize : defaultFinalBorderSize(ladder)) + " blocks";
        };
    }

    private static String onOff(boolean enabled) {
        return enabled ? "On" : "Off";
    }

    private static String formatEnum(Enum<?> value) {
        String lower = value.name().toLowerCase(Locale.ROOT).replace('_', ' ');
        return Character.toUpperCase(lower.charAt(0)) + lower.substring(1);
    }
}
