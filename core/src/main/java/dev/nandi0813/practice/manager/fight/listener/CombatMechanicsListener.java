package dev.nandi0813.practice.manager.fight.listener;

import com.destroystokyo.paper.event.entity.EntityKnockbackByEntityEvent;
import dev.nandi0813.practice.manager.backend.ConfigManager;
import dev.nandi0813.practice.manager.backend.LanguageManager;
import dev.nandi0813.practice.manager.fight.match.Match;
import dev.nandi0813.practice.manager.fight.match.MatchManager;
import dev.nandi0813.practice.manager.ladder.abstraction.Ladder;
import dev.nandi0813.practice.manager.profile.Profile;
import dev.nandi0813.practice.manager.profile.ProfileManager;
import dev.nandi0813.practice.util.actionbar.ActionBarPriority;
import io.papermc.paper.event.entity.EntityKnockbackEvent;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.bukkit.Material;
import org.bukkit.damage.DamageType;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.WindCharge;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.ProjectileLaunchEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Vector;

public class CombatMechanicsListener implements Listener {

    private static final long WIND_CHARGE_RECENT_MS = 5_000L;
    private static final float MACE_SMASH_MIN_FALL = 1.5F;

    private final Map<UUID, Long> recentWindChargeLaunches = new ConcurrentHashMap<>();

    private static boolean isWindChargeResetEnabled(Player player) {
        Match match = MatchManager.getInstance().getLiveMatchByPlayer(player);
        if (match != null) return match.isWindChargeResetEnabled();
        Ladder ladder = LegacyCombatListener.ladderOf(player);
        return ladder != null && ladder.isWindChargeReset();
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onWindChargeLaunch(ProjectileLaunchEvent e) {
        if (!(e.getEntity() instanceof WindCharge windCharge)) return;
        if (!(windCharge.getShooter() instanceof Player player)) return;

        if (!isWindChargeResetEnabled(player)) return;

        recentWindChargeLaunches.put(player.getUniqueId(), System.currentTimeMillis());
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onWindChargeReset(EntityKnockbackByEntityEvent e) {
        if (e.getCause() != EntityKnockbackEvent.Cause.EXPLOSION) return;
        if (!(e.getEntity() instanceof Player player)) return;

        if (!isWindChargeResetEnabled(player)) return;
        if (!isOwnWindCharge(e.getHitBy(), player)) return;
        if (isWearingElytra(player)) return;
        if (!shouldResetFallMomentum(player, e.getKnockback())) return;

        Vector velocity = player.getVelocity();
        if (velocity.getY() < 0.0) {
            velocity.setY(0.0);
            player.setVelocity(velocity);
        }
        player.setFallDistance(0.0F);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onMaceDamage(EntityDamageByEntityEvent e) {
        if (!ConfigManager.getBoolean("ACTION-BAR.MACE-DAMAGE.ENABLED", true)) return;
        if (!(e.getDamager() instanceof Player attacker)) return;
        if (!(e.getEntity() instanceof LivingEntity)) return;
        if (e.getFinalDamage() <= 0.0) return;

        Ladder ladder = LegacyCombatListener.ladderOf(attacker);
        if (ladder == null) return;
        if (!isMaceSmash(attacker, e)) return;

        Profile profile = ProfileManager.getInstance().getProfile(attacker);
        if (profile == null) return;

        String template = LanguageManager.getString("ACTION-BAR.MACE-DAMAGE");
        if (template == null || template.isEmpty()) return;

        int duration = Math.max(1, ConfigManager.getInt("ACTION-BAR.MACE-DAMAGE.DURATION-SECONDS", 2));
        String formatted = formatDamage(e.getFinalDamage());
        profile.getActionBar()
                .setMessage(
                        "mace_damage", template.replace("%damage%", formatted), duration, ActionBarPriority.HIGHEST);
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent e) {
        recentWindChargeLaunches.remove(e.getPlayer().getUniqueId());
    }

    private boolean isOwnWindCharge(Entity source, Player player) {
        if (source instanceof WindCharge windCharge) {
            return player.equals(windCharge.getShooter());
        }
        if (player.equals(source)) {
            Long launchedAt = recentWindChargeLaunches.get(player.getUniqueId());
            if (launchedAt != null && System.currentTimeMillis() - launchedAt <= WIND_CHARGE_RECENT_MS) {
                return true;
            }
        }
        return false;
    }

    static boolean isWearingElytra(Player player) {
        ItemStack chest = player.getInventory().getChestplate();
        return chest != null && chest.getType() == Material.ELYTRA;
    }

    static boolean shouldResetFallMomentum(Player player, Vector knockback) {
        if (knockback == null || knockback.getY() <= 0.0) return false;
        if (player.isOnGround()) return false;
        return player.getVelocity().getY() < 0.0 || player.getFallDistance() > 0.0F;
    }

    static boolean isMaceSmash(Player attacker, EntityDamageByEntityEvent event) {
        if (event.getDamageSource() != null && event.getDamageSource().getDamageType() == DamageType.MACE_SMASH) {
            return true;
        }
        ItemStack hand = attacker.getInventory().getItemInMainHand();
        return hand.getType() == Material.MACE && attacker.getFallDistance() > MACE_SMASH_MIN_FALL;
    }

    static String formatDamage(double damage) {
        double rounded = Math.round(damage * 10.0) / 10.0;
        if (rounded == Math.rint(rounded)) {
            return String.valueOf((long) rounded);
        }
        return String.format(Locale.ROOT, "%.1f", rounded);
    }
}
