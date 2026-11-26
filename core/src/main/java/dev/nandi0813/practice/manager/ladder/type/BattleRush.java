package dev.nandi0813.practice.manager.ladder.type;

import dev.nandi0813.practice.manager.fight.match.Match;
import dev.nandi0813.practice.manager.fight.match.Round;
import dev.nandi0813.practice.manager.fight.match.enums.RoundStatus;
import dev.nandi0813.practice.manager.ladder.abstraction.interfaces.*;
import dev.nandi0813.practice.manager.ladder.abstraction.normal.PortalFight;
import dev.nandi0813.practice.manager.ladder.enums.LadderType;
import lombok.Getter;
import lombok.Setter;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockFromToEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.player.PlayerBucketEmptyEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.jetbrains.annotations.NotNull;

public class BattleRush extends PortalFight
        implements LadderHandle, TempBuild, RespawnableLadder, TempBuildReturnDelay, CustomConfig {

    @Getter
    @Setter
    private int respawnTime;

    // Saved by using interface and LadderFile.java
    @Getter
    @Setter
    private int tempBuildReturnDelaySeconds;

    // Can't set variable here, because it overrides custom config's reading.
    @Getter
    @Setter
    private boolean resetPlayersOnVoidDeath;

    public BattleRush(String name, LadderType type) {
        super(name, type);
    }

    @Override
    public DeathResult handlePlayerDeath(Player player, Match match, Round round) {
        // BattleRush always respawns players - they only get eliminated by portal score
        if (resetPlayersOnVoidDeath && match.wasLastDeathVoid(player)) {
            for (Player other : match.getPlayers()) {
                if (other.equals(player)) continue;
                if (match.getCurrentStat(other).isSet()) continue;
                if (round.getTempKill(other) != null) continue;
                match.teleportPlayer(other);
            }
        }
        return DeathResult.TEMPORARY_DEATH;
    }

    @Override
    public String getRespawnLanguagePath() {
        return "BATTLE-RUSH";
    }

    @Override
    public boolean handleEvents(Event e, Match match) {
        if (e instanceof BlockBreakEvent) {
            onBlockBreak((BlockBreakEvent) e, match);
            TempBuild.onBlockBreak((BlockBreakEvent) e, match);
            return true;
        } else if (e instanceof BlockPlaceEvent) {
            onBlockPlace((BlockPlaceEvent) e, match);
            TempBuild.onBlockPlace((BlockPlaceEvent) e, match, tempBuildReturnDelaySeconds);
            return true;
        } else if (e instanceof PlayerBucketEmptyEvent) {
            onBucketEmpty((PlayerBucketEmptyEvent) e, match);
            TempBuild.onBucketEmpty((PlayerBucketEmptyEvent) e, match, tempBuildReturnDelaySeconds);
            return true;
        } else if (e instanceof BlockFromToEvent) {
            onLiquidFlow((BlockFromToEvent) e);
            return true;
        } else if (e instanceof PlayerMoveEvent) {
            onPlayerMove((PlayerMoveEvent) e, match);
            return true;
        } else if (e instanceof EntityDamageEvent) {
            onPlayerDamage((EntityDamageEvent) e, match);
            return true;
        }
        return false;
    }

    private static void onPlayerDamage(final @NotNull EntityDamageEvent e, final @NotNull Match match) {
        if (!(e.getEntity() instanceof Player player)) return;

        if (match.getCurrentRound().getRoundStatus().equals(RoundStatus.LIVE)) {
            e.setDamage(0);
            dev.nandi0813.practice.util.playerutil.PlayerUtil.healToMaxHealth(player);
        }
    }

    @Override
    public void setCustomConfig(YamlConfiguration config) {
        config.set("settings.reset-players-on-void-death", resetPlayersOnVoidDeath);
    }

    @Override
    public void getCustomConfig(YamlConfiguration config) {
        if (config.isBoolean("settings.reset-players-on-void-death")) {
            resetPlayersOnVoidDeath = config.getBoolean("settings.reset-players-on-void-death");
        }
    }
}
