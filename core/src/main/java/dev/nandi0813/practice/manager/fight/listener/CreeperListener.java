package dev.nandi0813.practice.manager.fight.listener;

import com.destroystokyo.paper.event.entity.CreeperIgniteEvent;
import dev.nandi0813.practice.ZonePractice;
import dev.nandi0813.practice.manager.fight.match.Match;
import dev.nandi0813.practice.manager.fight.match.MatchManager;
import dev.nandi0813.practice.manager.fight.match.enums.RoundStatus;
import dev.nandi0813.practice.manager.ladder.enums.LadderType;
import dev.nandi0813.practice.manager.ladder.type.Creeper;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.scheduler.BukkitRunnable;

public class CreeperListener implements Listener {

    private static final long SCAN_PERIOD_TICKS = 10L;
    private static final double TRIGGER_DISTANCE = 16.0;

    public CreeperListener() {
        new BukkitRunnable() {
            @Override
            public void run() {
                for (Match match : MatchManager.getInstance().getLiveMatches()) {
                    if (!isLiveCreeperMatch(match)) continue;
                    int fuseTicks = ((Creeper) match.getLadder()).getCreeperExplosionDelayTicks();

                    for (Player player : match.getPlayers()) {
                        if (!player.isValid() || player.isDead()) continue;
                        for (Entity entity :
                                player.getNearbyEntities(TRIGGER_DISTANCE, TRIGGER_DISTANCE, TRIGGER_DISTANCE)) {
                            if (entity instanceof org.bukkit.entity.Creeper creeper
                                    && creeper.isValid()
                                    && !creeper.isDead()
                                    && !creeper.isIgnited()) {
                                creeper.setMaxFuseTicks(fuseTicks);
                                creeper.ignite();
                            }
                        }
                    }
                }
            }
        }.runTaskTimer(ZonePractice.getInstance(), SCAN_PERIOD_TICKS, SCAN_PERIOD_TICKS);
    }

    @EventHandler
    public void onCreeperDamage(EntityDamageByEntityEvent event) {
        if (event.getEntity() instanceof org.bukkit.entity.Creeper
                && event.getDamager() instanceof org.bukkit.entity.Creeper
                && isLiveCreeperMatch(getCreeperMatch(event.getEntity().getLocation()))) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onCreeperIgnite(CreeperIgniteEvent event) {
        Match match = getCreeperMatch(event.getEntity().getLocation());
        if (isLiveCreeperMatch(match)) {
            event.getEntity().setMaxFuseTicks(((Creeper) match.getLadder()).getCreeperExplosionDelayTicks());
        }
    }

    @EventHandler
    public void onCreatureSpawn(CreatureSpawnEvent event) {
        if (!(event.getEntity() instanceof org.bukkit.entity.Creeper)) return;
        Match match = getCreeperMatch(event.getEntity().getLocation());
        if (match != null && !isLiveCreeperMatch(match)) event.setCancelled(true);
    }

    private static boolean isLiveCreeperMatch(Match match) {
        return match != null
                && match.getLadder().getType() == LadderType.CREEPER
                && match.getCurrentRound().getRoundStatus() == RoundStatus.LIVE;
    }

    private static Match getCreeperMatch(Location location) {
        for (Match match : MatchManager.getInstance().getLiveMatches()) {
            if (match.getLadder().getType() == LadderType.CREEPER
                    && match.getCuboid() != null
                    && match.getCuboid().contains(location)) return match;
        }
        return null;
    }
}
