package dev.nandi0813.practice.manager.ladder.abstraction;

import dev.nandi0813.practice.manager.arena.arenas.Arena;
import dev.nandi0813.practice.manager.backend.ConfigManager;
import dev.nandi0813.practice.manager.fight.border.BorderSettings;
import dev.nandi0813.practice.manager.fight.match.enums.MatchType;
import dev.nandi0813.practice.manager.ladder.enums.ItemPickupMode;
import dev.nandi0813.practice.manager.ladder.enums.LadderType;
import dev.nandi0813.practice.manager.ladder.util.LadderKnockback;
import dev.nandi0813.practice.util.Common;
import dev.nandi0813.practice.util.KitData;
import java.util.ArrayList;
import java.util.List;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.Setter;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;

@Getter
public abstract class Ladder {

    protected final String name;

    @Setter
    protected String displayName;

    protected ItemStack icon;

    @Setter
    protected LadderType type;

    @Setter
    protected boolean enabled;

    // Settings the admins/players can set.
    @Setter
    protected KitData kitData;

    protected final LadderKnockback ladderKnockback;

    @Setter
    protected boolean regen = true;

    @Setter
    protected boolean hunger = true;

    @Setter
    protected boolean build;

    @Setter
    protected double attackCooldownModifier = 1.0;

    @Setter
    protected int rounds = 1;

    protected int hearts = 10;

    // Cooldowns
    @Setter
    protected double enderPearlCooldown = ConfigManager.getDouble("MATCH-SETTINGS.COOLDOWN.ENDER-PEARL.SECONDS");

    @Setter
    protected double goldenAppleCooldown = ConfigManager.getDouble("MATCH-SETTINGS.COOLDOWN.GOLDEN-APPLE.SECONDS");

    @Setter
    protected double fireworkRocketCooldown =
            ConfigManager.getDouble("MATCH-SETTINGS.COOLDOWN.FIREWORK-ROCKET.SECONDS");

    @Setter
    protected double windChargeCooldown = ConfigManager.getDouble("MATCH-SETTINGS.COOLDOWN.WIND-CHARGE.SECONDS");

    protected List<MatchType> matchTypes = new ArrayList<>();

    // Cannot be set by player in custom
    @Setter
    protected int startCountdown = 3;

    @Setter
    protected int elytraStartDelay = 0;

    @Setter
    protected int tntFuseTime = 4;

    @Setter
    protected boolean tntAutoIgnite;

    @Setter
    protected boolean pullPlayersWithRod = true;

    @Setter
    protected ItemPickupMode itemPickupMode = ItemPickupMode.ENABLED;

    @Setter
    protected boolean legacyPearlVelocity = false;

    @Setter
    protected boolean legacyBlastProtection = false;

    @Setter
    protected boolean bedExplode = false;

    @Setter
    protected boolean windChargeReset = false;

    @Setter
    protected int maxDuration = 600;

    @Setter
    protected boolean multiRoundStartCountdown = true;

    @Setter
    protected boolean dropInventory = false;

    @Setter
    protected boolean startMove = true;

    @Setter
    protected boolean healthBelowName = false;

    @Setter
    protected boolean resetBuildAfterRound = false;

    // null until an admin sets it: the ladder type decides
    @Getter(AccessLevel.NONE)
    private Boolean crafting;

    @Setter
    protected boolean breakAllBlocks = false;

    @Setter
    protected int roundEndDelay = 3;

    @Setter
    protected boolean roundStatusTitles = true;

    @Setter
    protected boolean countdownTitles = true;

    @Setter
    protected boolean duelSettings = true;

    protected BorderSettings borderSettings = new BorderSettings();

    protected Ladder(String name, LadderType type) {
        this.name = name;
        this.displayName = name;
        this.type = type;
        this.kitData = new KitData();
        this.ladderKnockback = new LadderKnockback();
    }

    protected Ladder(Ladder ladder) {
        this.name = ladder.getName();
        this.displayName = ladder.getDisplayName();
        if (ladder.getIcon() != null) {
            this.icon = ladder.getIcon().clone();
        }
        this.kitData = new KitData(ladder.getKitData());
        this.type = ladder.getType();
        this.enabled = ladder.isEnabled();
        this.ladderKnockback = new LadderKnockback(ladder.getLadderKnockback());
        this.regen = ladder.isRegen();
        this.hunger = ladder.isHunger();
        this.build = ladder.isBuild();
        this.attackCooldownModifier = ladder.getAttackCooldownModifier();
        this.rounds = ladder.getRounds();
        this.hearts = ladder.getHearts();
        this.enderPearlCooldown = ladder.getEnderPearlCooldown();
        this.goldenAppleCooldown = ladder.getGoldenAppleCooldown();
        this.fireworkRocketCooldown = ladder.getFireworkRocketCooldown();
        this.windChargeCooldown = ladder.getWindChargeCooldown();
        this.matchTypes = new ArrayList<>(ladder.getMatchTypes());
        this.startCountdown = ladder.getStartCountdown();
        this.elytraStartDelay = ladder.getElytraStartDelay();
        this.tntFuseTime = ladder.getTntFuseTime();
        this.tntAutoIgnite = ladder.isTntAutoIgnite();
        this.pullPlayersWithRod = ladder.isPullPlayersWithRod();
        this.itemPickupMode = ladder.getItemPickupMode();
        this.legacyPearlVelocity = ladder.isLegacyPearlVelocity();
        this.legacyBlastProtection = ladder.isLegacyBlastProtection();
        this.bedExplode = ladder.isBedExplode();
        this.windChargeReset = ladder.isWindChargeReset();
        this.maxDuration = ladder.getMaxDuration();
        this.multiRoundStartCountdown = ladder.isMultiRoundStartCountdown();
        this.dropInventory = ladder.isDropInventory();
        this.startMove = ladder.isStartMove();
        this.healthBelowName = ladder.isHealthBelowName();
        this.resetBuildAfterRound = ladder.isResetBuildAfterRound();
        this.crafting = ladder.crafting;
        this.breakAllBlocks = ladder.isBreakAllBlocks();
        this.roundEndDelay = ladder.getRoundEndDelay();
        this.roundStatusTitles = ladder.isRoundStatusTitles();
        this.countdownTitles = ladder.isCountdownTitles();
        this.duelSettings = ladder.isDuelSettings();
        this.borderSettings = new BorderSettings(ladder.getBorderSettings());
    }

    public abstract List<Arena> getArenas();

    public boolean isCrafting() {
        if (crafting != null) return crafting;
        return type == LadderType.BUILD || type == LadderType.SKYWARS || type == LadderType.PILLARS;
    }

    public void setCrafting(boolean crafting) {
        this.crafting = crafting;
    }

    public void setHearts(int hearts) {
        this.hearts = Math.clamp(hearts, 1, 20);
    }

    public List<Arena> getAvailableArenas() {
        List<Arena> arenas = new ArrayList<>();
        for (Arena arena : getArenas()) if (arena.getAvailableArena(this) != null) arenas.add(arena);
        return arenas;
    }

    public void setIcon(final ItemStack icon) {
        if (icon == null || icon.getType().equals(Material.AIR)) {
            return;
        }

        this.icon = icon.clone();

        String iconDisplayName = Common.getItemDisplayNameMiniMessage(icon);
        if (!iconDisplayName.isBlank()) {
            this.displayName = iconDisplayName;
        } else {
            this.displayName = name;
        }
    }

    public ItemStack getIcon() {
        if (this.icon == null) return null;
        return this.icon.clone();
    }

    public abstract void setData();

    public abstract void getData();

    public abstract boolean isReadyToEnable();
}
