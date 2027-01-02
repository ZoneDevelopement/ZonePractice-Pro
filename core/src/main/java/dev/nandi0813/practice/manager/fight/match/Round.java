package dev.nandi0813.practice.manager.fight.match;

import dev.nandi0813.api.Event.Match.MatchRoundEndEvent;
import dev.nandi0813.api.Event.Match.MatchRoundStartEvent;
import dev.nandi0813.practice.ZonePractice;
import dev.nandi0813.practice.manager.fight.border.BorderSettings;
import dev.nandi0813.practice.manager.fight.border.ShrinkingBorder;
import dev.nandi0813.practice.manager.fight.match.enums.RoundStatus;
import dev.nandi0813.practice.manager.fight.match.enums.TeamEnum;
import dev.nandi0813.practice.manager.fight.match.interfaces.Team;
import dev.nandi0813.practice.manager.fight.match.runnable.round.RoundEndRunnable;
import dev.nandi0813.practice.manager.fight.match.runnable.round.RoundStartRunnable;
import dev.nandi0813.practice.manager.fight.match.util.ElytraStartDelay;
import dev.nandi0813.practice.manager.fight.match.util.MatchFightPlayer;
import dev.nandi0813.practice.manager.fight.match.util.MatchUtil;
import dev.nandi0813.practice.manager.fight.match.util.TempKillPlayer;
import dev.nandi0813.practice.manager.fight.util.BedUtil;
import dev.nandi0813.practice.manager.fight.util.Stats.Statistic;
import dev.nandi0813.practice.manager.gui.setup.ladder.laddersettings.Settings.SettingType;
import dev.nandi0813.practice.manager.ladder.abstraction.normal.NormalLadder;
import dev.nandi0813.practice.manager.ladder.type.GhastPvp;
import dev.nandi0813.practice.manager.ladder.type.Pillars;
import dev.nandi0813.practice.manager.ladder.type.Randomizer;
import dev.nandi0813.practice.manager.nametag.NametagManager;
import dev.nandi0813.practice.manager.profile.ProfileManager;
import dev.nandi0813.practice.util.Common;
import dev.nandi0813.practice.util.StringUtil;
import dev.nandi0813.practice.util.entityhider.PlayerHider;
import dev.nandi0813.practice.util.playerutil.PlayerUtil;
import java.util.*;
import lombok.Getter;
import lombok.Setter;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;

@Getter
public abstract class Round extends BukkitRunnable {

    protected final Match match;
    protected final int roundNumber;

    @Setter
    protected RoundStatus roundStatus = RoundStatus.START; // Ha azt írja hogy nincs használva bugos

    protected final Map<UUID, Statistic> statistics = new HashMap<>();

    // Ladder specific variables
    protected final Map<TeamEnum, Boolean> bedStatus = new EnumMap<>(TeamEnum.class);
    protected final List<TempKillPlayer> tempDead = new ArrayList<>();

    protected int durationTime = 0;
    protected RoundStartRunnable roundStartRunnable;
    protected ShrinkingBorder border;

    @Setter
    protected RoundEndRunnable roundEndRunnable;

    protected Round(Match match, int roundNumber) {
        this.match = match;
        this.roundNumber = roundNumber;

        if (MatchUtil.isLadderBedRelated(match.getLadder())) {
            for (TeamEnum team : TeamEnum.values()) this.bedStatus.put(team, true);

            // Set the beds
            BedUtil.placeBed(
                    match.getArena().getBedLoc1().getLocation(),
                    match.getArena().getBedLoc1().getFacing());
            BedUtil.placeBed(
                    match.getArena().getBedLoc2().getLocation(),
                    match.getArena().getBedLoc2().getFacing());
        }

        for (Player player : match.getPlayers()) {
            UUID playerUuid = ProfileManager.getInstance().getUuids().get(player);

            Statistic statistic = new Statistic(playerUuid);
            this.statistics.put(playerUuid, statistic);
        }
    }

    public void startRound() {
        this.match.clearRoundDeathCauses();
        this.roundStartRunnable = new RoundStartRunnable(this).begin();

        Randomizer randomizer = match.getLadder() instanceof Randomizer r ? r : null;
        NormalLadder sharedKitLadder = randomizer != null && randomizer.isSharedKit() ? randomizer.rollLadder() : null;

        for (Player player : match.getPlayers()) {
            match.teleportPlayer(player);
            NametagManager.getInstance().preserveTabListName(player);

            PlayerUtil.setFightPlayer(player, match);

            MatchFightPlayer matchFightPlayer = match.getMatchPlayers().get(player);
            if (randomizer != null) {
                NormalLadder rolled = randomizer.isSharedKit() ? sharedKitLadder : randomizer.rollLadder();
                matchFightPlayer.setRolledLadder(rolled);
                if (rolled != null) Common.sendLang(player, "MATCH.RANDOMIZER-KIT", "%kit%", rolled.getDisplayName());
            }
            matchFightPlayer.setKitChooserOrKit(
                    match instanceof Team ? ((Team) match).getTeam(player) : TeamEnum.TEAM1);

            matchFightPlayer.applyKitEffectsLater();
        }

        if (match.getLadder() instanceof GhastPvp ghastPvp) ghastPvp.spawnGhasts(this);

        this.match.getGateController().prepare();

        this.showPlayersToEachOther();

        Bukkit.getPluginManager().callEvent(new MatchRoundStartEvent(this.match, this.roundNumber));
    }

    public void endRound() {
        this.closeAllStatistics();

        Bukkit.getPluginManager().callEvent(new MatchRoundEndEvent(this.match, this.roundNumber));
        this.stopBorder();
        if (match.getLadder() instanceof GhastPvp ghastPvp) ghastPvp.removeGhasts(this);

        for (TempKillPlayer tempKillPlayer : new ArrayList<>(this.tempDead)) tempKillPlayer.cancel(true);

        boolean isEndMatch = match.isEndMatch();

        // Determine whether the arena needs to be rolled back before the next round.
        boolean needsReset =
                !isEndMatch && (!this.match.getLadder().isBuild() || this.match.isResetBuildAfterRoundEnabled());

        if (this.roundStartRunnable != null) this.roundStartRunnable.cancel();

        if (isEndMatch) {
            // Match is over — start the end countdown normally.
            if (this.roundEndRunnable == null) {
                this.roundEndRunnable = new RoundEndRunnable(this, true).begin();
            } else {
                if (!this.roundEndRunnable.isEnded()) {
                    this.roundEndRunnable.cancel();
                    this.roundEndRunnable = new RoundEndRunnable(this, true).begin();
                }
            }
        } else if (needsReset) {
            // Non-ending round that requires an arena rollback.
            // Delay rollback until after ROUND_END_DELAY so death effects/titles stay visible.
            // suppressNextRound=true because rollback callback will start the next round.
            this.roundEndRunnable = new RoundEndRunnable(this, false, true, true).begin();
        } else {
            // Non-ending round, no reset needed — start the next round immediately.
            this.roundEndRunnable = new RoundEndRunnable(this, false).begin();
        }

        if (this.isRunning()) Bukkit.getScheduler().cancelTask(this.getTaskId());

        this.match.initMatchStatsGuis();

        // Send the end message to the players
        this.sendEndMessage(isEndMatch);
        if (!isEndMatch) this.match.sendRoundInventories(this.roundNumber);
    }

    public abstract void sendEndMessage(boolean endMatch);

    public abstract Match getMatch();

    public void closeAllStatistics() {
        for (Statistic statistic : statistics.values()) statistic.end(false);
    }

    public TempKillPlayer getTempKill(Player player) {
        for (TempKillPlayer tempKillPlayer : this.tempDead)
            if (tempKillPlayer.getPlayer().equals(player)) return tempKillPlayer;
        return null;
    }

    /*
     * Runnable stuff
     */
    @Getter
    @Setter
    private boolean running = false;

    public void beginRunnable() {
        this.runTaskTimer(ZonePractice.getInstance(), 0, 20L);
        this.running = true;
        this.startBorder();
    }

    public void startBorder() {
        this.stopBorder();
        BorderSettings borderSettings =
                this.match.getLadder().getType().getSettingTypes().contains(SettingType.SHRINKING_BORDER)
                        ? this.match.getEffectiveBorderSettings()
                        : null;
        this.border = ShrinkingBorder.create(
                this.match, borderSettings, this.match.getArena().isStaticBorder());
    }

    public void stopBorder() {
        if (this.border == null) return;
        this.border.stop();
        this.border = null;
    }

    @Override
    public void run() {
        durationTime++;
        if (this.border != null) this.border.tick();

        int elytraDelay = this.match.getLadder().getElytraStartDelay();
        // +1 because the first run comes right when the round goes live.
        if (this.roundStatus == RoundStatus.LIVE && elytraDelay > 0 && this.durationTime == elytraDelay + 1)
            this.match.getPlayers().forEach(ElytraStartDelay::restore);
        if (this.roundStatus == RoundStatus.LIVE && this.match.getLadder() instanceof Pillars pillars)
            pillars.giveItems(this.match, this.durationTime);

        int glowTime = this.match.getEffectiveGlowTime();
        if (this.roundStatus == RoundStatus.LIVE && glowTime > 0 && this.durationTime == glowTime) {
            PotionEffect glow =
                    new PotionEffect(PotionEffectType.GLOWING, PotionEffect.INFINITE_DURATION, 0, false, false, false);
            for (Player living : this.match.getLivingPlayers()) {
                living.addPotionEffect(glow);
            }
        }
    }

    public String getFormattedTime() {
        return StringUtil.formatMillisecondsToMinutes(durationTime * 1000L);
    }

    private void showPlayersToEachOther() {
        for (Player player1 : this.match.players) {
            for (Player player2 : this.match.players) {
                if (player1 != player2) {
                    PlayerHider.getInstance().showPlayer(player1, player2);
                }
            }
        }
    }
}
