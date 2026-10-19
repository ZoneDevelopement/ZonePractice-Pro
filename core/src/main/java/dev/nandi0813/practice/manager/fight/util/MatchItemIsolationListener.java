package dev.nandi0813.practice.manager.fight.util;

import static dev.nandi0813.practice.util.PermanentConfig.FIGHT_ENTITY;

import com.destroystokyo.paper.event.entity.EntityKnockbackByEntityEvent;
import com.destroystokyo.paper.event.entity.ExperienceOrbMergeEvent;
import com.destroystokyo.paper.event.player.PlayerPickupExperienceEvent;
import dev.nandi0813.practice.manager.fight.match.Match;
import dev.nandi0813.practice.manager.fight.match.MatchManager;
import io.papermc.paper.event.entity.EntityKnockbackEvent;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ExperienceOrb;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.entity.ThrownExpBottle;
import org.bukkit.entity.WindCharge;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.entity.EntityTargetLivingEntityEvent;
import org.bukkit.event.entity.ExpBottleEvent;
import org.bukkit.event.entity.ExplosionPrimeEvent;
import org.bukkit.event.entity.ProjectileLaunchEvent;
import org.bukkit.event.world.GenericGameEvent;

public class MatchItemIsolationListener implements Listener {

    private static Match basicMatch(Entity entity) {
        Match match = BlockUtil.getMetadata(entity, FIGHT_ENTITY, Match.class);
        return match != null && !match.getLadder().isBuild() ? match : null;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onLaunch(ProjectileLaunchEvent e) {
        Projectile projectile = e.getEntity();
        if (!(projectile instanceof WindCharge || projectile instanceof ThrownExpBottle)) return;
        if (!(projectile.getShooter() instanceof Player player)) return;

        Match match = MatchManager.getInstance().getLiveMatchByPlayer(player);
        if (match != null && !match.getLadder().isBuild()) {
            BlockUtil.setMetadata(projectile, FIGHT_ENTITY, match);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onExpBottle(ExpBottleEvent e) {
        Match match = basicMatch(e.getEntity());
        if (match == null) return;

        int xp = e.getExperience();
        e.setExperience(0);

        if (xp > 0) {
            e.getEntity().getWorld().spawn(e.getEntity().getLocation(), ExperienceOrb.class, orb -> {
                orb.setExperience(xp);
                BlockUtil.setMetadata(orb, FIGHT_ENTITY, match);
                match.addEntityChange(orb);
            });
        }

        if (e.getShowEffect()) {
            EntityHiderListener.getInstance().effectTo.addAll(match.getPlayers());
            EntityHiderListener.getInstance().effectTo.addAll(match.getSpectators());
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onExpPickup(PlayerPickupExperienceEvent e) {
        Match match = basicMatch(e.getExperienceOrb());
        if (match != null && MatchManager.getInstance().getLiveMatchByPlayer(e.getPlayer()) != match) {
            e.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onOrbTarget(EntityTargetLivingEntityEvent e) {
        if (!(e.getEntity() instanceof ExperienceOrb)) return;
        Match match = basicMatch(e.getEntity());
        if (match == null) return;

        if (e.getTarget() instanceof Player player
                && MatchManager.getInstance().getLiveMatchByPlayer(player) != match) {
            e.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onOrbMerge(ExperienceOrbMergeEvent e) {
        Match source = BlockUtil.getMetadata(e.getMergeSource(), FIGHT_ENTITY, Match.class);
        Match target = BlockUtil.getMetadata(e.getMergeTarget(), FIGHT_ENTITY, Match.class);
        if (!Objects.equals(source, target)) {
            e.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onWindPrime(ExplosionPrimeEvent e) {
        if (!(e.getEntity() instanceof WindCharge)) return;
        Match match = basicMatch(e.getEntity());
        if (match == null) return;

        Set<UUID> allowed = Stream.concat(match.getPlayers().stream(), match.getSpectators().stream())
                .map(Player::getUniqueId)
                .collect(Collectors.toSet());
        EntityHiderListener.getInstance()
                .addPrivateExplosion(
                        e.getEntity().getX(),
                        e.getEntity().getY(),
                        e.getEntity().getZ(),
                        allowed);
    }

    // Explosions caused by a non-build match only push that match's fighters (shared arenas).
    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onExplosionKnockback(EntityKnockbackByEntityEvent e) {
        if (e.getCause() != EntityKnockbackEvent.Cause.EXPLOSION) return;

        Entity source = e.getHitBy();
        Match match;
        if (source instanceof WindCharge) {
            match = basicMatch(source);
        } else if (source instanceof Player shooter) {
            Match shooterMatch = MatchManager.getInstance().getLiveMatchByPlayer(shooter);
            match = shooterMatch != null && !shooterMatch.getLadder().isBuild() ? shooterMatch : null;
        } else {
            return;
        }
        if (match == null) return;

        if (!(e.getEntity() instanceof Player player && match.getPlayers().contains(player))) {
            e.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onWindExplode(EntityExplodeEvent e) {
        if (!(e.getEntity() instanceof WindCharge)) return;
        if (basicMatch(e.getEntity()) != null) {
            e.blockList().clear();
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onGameEvent(GenericGameEvent e) {
        Entity entity = e.getEntity();
        if (!(entity instanceof WindCharge || entity instanceof ThrownExpBottle)) return;
        if (basicMatch(entity) != null) {
            e.setCancelled(true);
        }
    }
}
