package dev.nandi0813.practice.manager.fight.match.listener;

import dev.nandi0813.practice.ZonePractice;
import dev.nandi0813.practice.manager.backend.LanguageManager;
import dev.nandi0813.practice.manager.fight.match.Match;
import dev.nandi0813.practice.manager.fight.match.enums.RoundStatus;
import dev.nandi0813.practice.manager.fight.match.interfaces.Team;
import dev.nandi0813.practice.manager.ladder.type.GhastPvp;
import dev.nandi0813.practice.manager.ladder.type.GhastPvp.GhastSlot;
import dev.nandi0813.practice.manager.server.sound.SoundManager;
import dev.nandi0813.practice.manager.server.sound.SoundType;
import dev.nandi0813.practice.util.Common;
import io.papermc.paper.entity.TeleportFlag;
import java.util.ArrayList;
import java.util.List;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Arrow;
import org.bukkit.entity.Entity;
import org.bukkit.entity.HappyGhast;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.entity.TNTPrimed;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.EntityRegainHealthEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.vehicle.VehicleMoveEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.potion.PotionEffect;
import org.bukkit.util.Vector;

public class GhastPvpListener implements Listener {

    @EventHandler(priority = EventPriority.HIGH)
    public void onGhastDamage(EntityDamageEvent e) {
        GhastSlot slot = GhastPvp.slotOf(e.getEntity());
        if (slot == null) return;

        Match match = slot.match();
        Player attacker = attackerOf(e);
        if (attacker == null
                || !match.getCurrentRound().getRoundStatus().equals(RoundStatus.LIVE)
                || !match.getPlayers().contains(attacker)
                || match.getCurrentRound().getTempKill(attacker) != null
                || match.getCurrentStat(attacker).isSet()) {
            e.setCancelled(true);
            return;
        }

        if (!(match instanceof Team team)) {
            e.setCancelled(true);
            return;
        }
        if (team.getTeam(attacker) == slot.team()) {
            if (e instanceof EntityDamageByEntityEvent byEntity
                    && byEntity.getDamager() instanceof Arrow arrow
                    && (arrow.getBasePotionType() != null
                            || !arrow.getCustomEffects().isEmpty())) {
                // Healing arrows shot at your own ghast: its effects are applied to the ghast instead.
                e.setCancelled(true);
                List<PotionEffect> effects = new ArrayList<>(arrow.getCustomEffects());
                if (arrow.getBasePotionType() != null)
                    effects.addAll(arrow.getBasePotionType().getPotionEffects());
                slot.entity().addPotionEffects(effects);
                arrow.remove();
                return;
            }

            e.setCancelled(true);
            Common.sendLang(attacker, "MATCH.GHAST-PVP.CANT-DAMAGE-OWN-GHAST");
            return;
        }

        // The damage is applied after this event, so the bar is updated on the next tick.
        Bukkit.getScheduler().runTask(ZonePractice.getInstance(), () -> GhastPvp.updateBar(slot));
    }

    @EventHandler(ignoreCancelled = true, priority = EventPriority.MONITOR)
    public void onGhastHeal(EntityRegainHealthEvent e) {
        GhastSlot slot = GhastPvp.slotOf(e.getEntity());
        if (slot == null) return;

        Bukkit.getScheduler().runTask(ZonePractice.getInstance(), () -> GhastPvp.updateBar(slot));
    }

    @EventHandler
    public void onGhastDeath(EntityDeathEvent e) {
        GhastSlot slot = GhastPvp.slotOf(e.getEntity());
        if (slot == null) return;

        e.getDrops().clear();
        e.setDroppedExp(0);
        GhastPvp.forgetGhast(e.getEntity());

        Match match = slot.match();
        match.sendMessage(
                LanguageManager.getString(
                                "MATCH." + match.getType().getPathName() + ".LADDER-SPECIFIC.GHAST-PVP.GHAST-KILLED")
                        .replace("%team%", slot.team().getNameMM())
                        .replace("%teamColor%", slot.team().getColorMM()),
                true);
        SoundManager.getInstance().getSound(SoundType.BED_BREAK).play(match.getPlayers());

        for (Player player : Bukkit.getOnlinePlayers()) player.hideBossBar(slot.bar());
    }

    @EventHandler(ignoreCancelled = true)
    public void onGhastInteract(PlayerInteractEntityEvent e) {
        GhastSlot slot = GhastPvp.slotOf(e.getRightClicked());
        if (slot == null) return;

        // Vanilla interaction is cancelled (shears, leads, snowballs, harness swaps); riding is done by hand.
        e.setCancelled(true);
        if (e.getHand() != EquipmentSlot.HAND) return;

        Player player = e.getPlayer();
        Match match = slot.match();
        if (!match.getCurrentRound().getRoundStatus().equals(RoundStatus.LIVE)
                || !match.getPlayers().contains(player)
                || match.getCurrentRound().getTempKill(player) != null
                || match.getCurrentStat(player).isSet()
                || player.isInsideVehicle()
                || !(match instanceof Team team)) return;

        if (team.getTeam(player) != slot.team()) {
            Common.sendLang(player, "MATCH.GHAST-PVP.CANT-RIDE-ENEMY-GHAST");
            return;
        }
        if (slot.entity().getPassengers().size() >= 4) return; // vanilla happy ghast seat count
        slot.entity().addPassenger(player);
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onGhastMove(VehicleMoveEvent e) {
        GhastSlot slot = GhastPvp.slotOf(e.getVehicle());
        if (slot == null) return;

        Location confined = GhastPvp.confineMove(slot, e.getFrom(), e.getTo());
        if (confined == null) return;

        HappyGhast ghast = slot.entity();
        ghast.setVelocity(new Vector());
        ghast.teleport(confined, TeleportFlag.EntityState.RETAIN_PASSENGERS);
    }

    private static Player attackerOf(EntityDamageEvent e) {
        if (!(e instanceof EntityDamageByEntityEvent byEntity)) return null;

        Entity damager = byEntity.getDamager();
        if (damager instanceof Player player) return player;
        if (damager instanceof Projectile projectile && projectile.getShooter() instanceof Player shooter)
            return shooter;
        if (damager instanceof TNTPrimed tnt && tnt.getSource() instanceof Player source) return source;
        return null;
    }
}
