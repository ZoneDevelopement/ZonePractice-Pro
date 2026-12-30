package dev.nandi0813.practice.manager.ladder.type;

import static dev.nandi0813.practice.util.PermanentConfig.PLACED_IN_FIGHT;

import dev.nandi0813.practice.manager.arena.util.ArenaUtil;
import dev.nandi0813.practice.manager.backend.ConfigManager;
import dev.nandi0813.practice.manager.fight.match.Match;
import dev.nandi0813.practice.manager.fight.match.enums.RoundStatus;
import dev.nandi0813.practice.manager.fight.match.util.KnockbackUtil;
import dev.nandi0813.practice.manager.fight.match.util.TeamUtil;
import dev.nandi0813.practice.manager.fight.util.BlockUtil;
import dev.nandi0813.practice.manager.fight.util.ChangedBlock;
import dev.nandi0813.practice.manager.ladder.abstraction.interfaces.LadderHandle;
import dev.nandi0813.practice.manager.ladder.abstraction.normal.BedFight;
import dev.nandi0813.practice.manager.ladder.enums.LadderType;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.entity.TNTPrimed;
import org.bukkit.event.Event;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.jetbrains.annotations.NotNull;

public class BedWars extends BedFight implements LadderHandle {

    private static final double TNT_JUMP_HORIZONTAL =
            ConfigManager.getDouble("MATCH-SETTINGS.BEDWARS.TNT-JUMP.HORIZONTAL");
    private static final double TNT_JUMP_VERTICAL = ConfigManager.getDouble("MATCH-SETTINGS.BEDWARS.TNT-JUMP.VERTICAL");
    private static final double TNT_SELF_DAMAGE =
            ConfigManager.getDouble("MATCH-SETTINGS.BEDWARS.TNT-JUMP.SELF-DAMAGE");
    private static final double TNT_OTHER_DAMAGE =
            ConfigManager.getDouble("MATCH-SETTINGS.BEDWARS.TNT-JUMP.OTHER-DAMAGE");

    public BedWars(String name, LadderType type) {
        super(name, type);
    }

    @Override
    public String getRespawnLanguagePath() {
        return "BED-WARS";
    }

    @Override
    public boolean handleEvents(Event e, Match match) {
        if (e instanceof EntityDamageEvent) {
            onPlayerDamage((EntityDamageEvent) e, match);
            return true;
        } else if (e instanceof PlayerDropItemEvent) {
            onItemDrop((PlayerDropItemEvent) e);
            return true;
        } else if (e instanceof PlayerMoveEvent) {
            onPlayerMove((PlayerMoveEvent) e, match);
            return true;
        } else if (e instanceof BlockBreakEvent) {
            onBedDestroy((BlockBreakEvent) e, match);
            return true;
        } else if (e instanceof BlockPlaceEvent) {
            onBlockPlace((BlockPlaceEvent) e, match);
            return true;
        }
        return false;
    }

    private static void onBlockPlace(final @NotNull BlockPlaceEvent e, final @NotNull Match match) {
        Block block = e.getBlockPlaced();
        BlockUtil.setMetadata(block, PLACED_IN_FIGHT, match);
        match.addBlockChange(new ChangedBlock(e));

        Block underBlock = e.getBlockPlaced().getLocation().subtract(0, 1, 0).getBlock();
        if (ArenaUtil.turnsToDirt(underBlock)) match.getFightChange().addArenaBlockChange(new ChangedBlock(underBlock));
    }

    private static void onPlayerDamage(final @NotNull EntityDamageEvent e, final Match match) {
        if (!(e.getEntity() instanceof Player player)) return;

        if (!match.getCurrentRound().getRoundStatus().equals(RoundStatus.LIVE)) e.setCancelled(true);
        if (match.getCurrentStat(player).isSet()) return;

        EntityDamageEvent.DamageCause cause = e.getCause();
        if (cause.equals(EntityDamageEvent.DamageCause.FALL) && !match.isFallDamageEnabled()) {
            e.setCancelled(true);
        }

        if (e instanceof EntityDamageByEntityEvent byEntity && byEntity.getDamager() instanceof TNTPrimed tnt) {
            if (e.isCancelled()) return;

            if (tnt.getSource() instanceof Player source && !source.equals(player)) {
                if (TeamUtil.isSaveTeamMate(match, source, player)) {
                    e.setCancelled(true);
                    return;
                }
                if (TNT_OTHER_DAMAGE >= 0) e.setDamage(TNT_OTHER_DAMAGE);
                return;
            }

            if (tnt.getSource() instanceof Player) {
                e.setDamage(TNT_SELF_DAMAGE);
                KnockbackUtil.applyTntKnockback(player, tnt, TNT_JUMP_HORIZONTAL, TNT_JUMP_VERTICAL);
            } else if (TNT_OTHER_DAMAGE >= 0) {
                e.setDamage(TNT_OTHER_DAMAGE);
            }
        }
    }
}
