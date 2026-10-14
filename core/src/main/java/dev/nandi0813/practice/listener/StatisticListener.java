package dev.nandi0813.practice.listener;

import dev.nandi0813.practice.ZonePractice;
import dev.nandi0813.practice.manager.backend.ConfigManager;
import dev.nandi0813.practice.manager.fight.ffa.FFAManager;
import dev.nandi0813.practice.manager.fight.ffa.game.FFA;
import dev.nandi0813.practice.manager.fight.match.Match;
import dev.nandi0813.practice.manager.fight.match.MatchManager;
import dev.nandi0813.practice.manager.fight.match.enums.RoundStatus;
import dev.nandi0813.practice.manager.fight.util.PlayerUtil;
import dev.nandi0813.practice.manager.fight.util.Stats.Statistic;
import dev.nandi0813.practice.manager.ladder.type.Boxing;
import dev.nandi0813.practice.manager.profile.Profile;
import dev.nandi0813.practice.manager.profile.ProfileManager;
import dev.nandi0813.practice.manager.profile.enums.ProfileStatus;
import dev.nandi0813.practice.manager.sidebar.SidebarManager;
import io.papermc.paper.event.player.PrePlayerAttackEntityEvent;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import lombok.Getter;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.entity.ThrownPotion;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.PotionSplashEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;
import org.jetbrains.annotations.NotNull;

public class StatisticListener implements Listener {

    private boolean CUSTOM_COOLDOWN_ENABLED;
    private boolean ONLY_SWORD;
    private double CUSTOM_COOLDOWN_VALUE;

    @Getter
    protected final ZonePractice practice = ZonePractice.getInstance();

    @Getter
    protected static final Map<Player, Integer> CURRENT_CPS = new ConcurrentHashMap<>();

    @Getter
    protected static final Map<Player, Integer> CPS = new ConcurrentHashMap<>();

    @Getter
    protected static final Map<Player, Integer> CURRENT_COMBO = new ConcurrentHashMap<>();

    private static final Map<UUID, Float> ATTACK_STRENGTH = new ConcurrentHashMap<>();

    public StatisticListener() {
        Bukkit.getScheduler()
                .runTaskLater(
                        ZonePractice.getInstance(),
                        () -> {
                            CUSTOM_COOLDOWN_ENABLED =
                                    ConfigManager.getBoolean("MATCH-SETTINGS.BOXING.CUSTOM-ATTACK-COOLDOWN.ENABLED");
                            ONLY_SWORD =
                                    ConfigManager.getBoolean("MATCH-SETTINGS.BOXING.CUSTOM-ATTACK-COOLDOWN.ONLY-SWORD");
                            double value =
                                    ConfigManager.getDouble("MATCH-SETTINGS.BOXING.CUSTOM-ATTACK-COOLDOWN.COUNT-FROM");
                            if (value < 0.0 || value > 1.0) {
                                value = 0.0;
                            }
                            CUSTOM_COOLDOWN_VALUE = value;
                        },
                        20L);
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onClick(PlayerInteractEvent e) {
        Player player = e.getPlayer();
        Profile profile = ProfileManager.getInstance().getProfile(player);

        if (PlayerUtil.getItemInUse(player, Material.FISHING_ROD) != null) {
            return;
        }

        Statistic statistic = null;
        switch (profile.getStatus()) {
            case MATCH:
                Match match = MatchManager.getInstance().getLiveMatchByPlayer(player);
                if (match != null && match.getCurrentRound().getRoundStatus().equals(RoundStatus.LIVE)) {
                    statistic = match.getCurrentStat(player);
                }
                break;
            case FFA:
                FFA ffa = FFAManager.getInstance().getFFAByPlayer(player);
                if (ffa != null) {
                    statistic = ffa.getStatistics().get(player);
                }
                break;
        }

        if (!e.getAction().equals(Action.LEFT_CLICK_AIR) && !e.getAction().equals(Action.LEFT_CLICK_BLOCK)) {
            return;
        }

        if (statistic == null || statistic.isSet()) {
            return;
        }

        CURRENT_CPS.putIfAbsent(player, 1);
        CURRENT_CPS.computeIfPresent(player, (key, val) -> val + 1);

        BukkitRunnable task = cpsRunnable(statistic, player);
        task.runTaskLaterAsynchronously(ZonePractice.getInstance(), 20L);
    }

    protected static @NotNull BukkitRunnable cpsRunnable(final Statistic statistic, Player player) {
        return new BukkitRunnable() {
            @Override
            public void run() {
                // Remove atomically — avoids the TOCTOU race between containsKey and get
                // that can return null and cause an NPE when unboxing to int.
                Integer current = CURRENT_CPS.remove(player);
                if (current != null && current > 2) {
                    statistic.getCps().put(System.currentTimeMillis(), current);
                    CPS.put(player, current);
                }
            }
        };
    }

    protected static @NotNull BukkitRunnable hitRunnable(
            final Player attacker,
            final Statistic attackerStats,
            final Player defender,
            final Statistic defenderStats) {
        return new BukkitRunnable() {
            @Override
            public void run() {
                if (attackerStats != null) {
                    attackerStats.setHit(attackerStats.getHit() + 1);

                    CURRENT_COMBO.putIfAbsent(attacker, 1);
                    CURRENT_COMBO.computeIfPresent(attacker, (key, val) -> val + 1);
                }

                if (defenderStats != null) {
                    defenderStats.setGetHit(defenderStats.getGetHit() + 1);

                    if (CURRENT_COMBO.containsKey(defender)
                            && defenderStats.getLongestCombo() < CURRENT_COMBO.get(defender)) {
                        defenderStats.setLongestCombo(CURRENT_COMBO.get(defender));
                    }
                    CURRENT_COMBO.put(defender, 0);
                }

                // Immediately update scoreboards for real-time hit counter display
                // Schedule on main thread since scoreboard updates must be on main thread
                if (attacker != null && defender != null) {
                    ZonePractice.getInstance()
                            .getServer()
                            .getScheduler()
                            .runTask(
                                    ZonePractice.getInstance(),
                                    () -> SidebarManager.getInstance().updatePlayersSidebar(attacker, defender));
                }
            }
        };
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onAttackAttempt(PrePlayerAttackEntityEvent e) {
        if (!e.willAttack()) return;
        ATTACK_STRENGTH.put(e.getPlayer().getUniqueId(), e.getPlayer().getAttackCooldown());
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent e) {
        ATTACK_STRENGTH.remove(e.getPlayer().getUniqueId());
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onPlayerHit(EntityDamageByEntityEvent e) {
        if (e.isCancelled()) return;

        if (!(e.getDamager() instanceof Player attacker)) return;
        Float swingStrength = ATTACK_STRENGTH.remove(attacker.getUniqueId());
        float attackStrength = swingStrength != null ? swingStrength : attacker.getAttackCooldown();
        Profile attackerProfile = ProfileManager.getInstance().getProfile(attacker);

        if (!(e.getEntity() instanceof Player defender)) return;
        Profile defenderProfile = ProfileManager.getInstance().getProfile(defender);

        Statistic attackerStats = null;
        Statistic defenderStats = null;
        switch (attackerProfile.getStatus()) {
            case MATCH:
                if (!defenderProfile.getStatus().equals(ProfileStatus.MATCH)) return;

                Match match = MatchManager.getInstance().getLiveMatchByPlayer(attacker);
                if (match == null) return;
                if (!match.getCurrentRound().getRoundStatus().equals(RoundStatus.LIVE)) return;

                attackerStats = match.getCurrentStat(attacker);
                defenderStats = match.getCurrentStat(defender);

                if (match.getLadder() instanceof Boxing) {
                    if (CUSTOM_COOLDOWN_ENABLED) {
                        if (attackStrength < CUSTOM_COOLDOWN_VALUE) {
                            return;
                        }
                        if (ONLY_SWORD) {
                            ItemStack itemInHand = attacker.getInventory().getItemInMainHand();
                            if (!itemInHand.getType().name().toUpperCase().contains("SWORD")) {
                                return;
                            }
                        }
                    }
                }
                break;
            case FFA:
                FFA ffa = FFAManager.getInstance().getFFAByPlayer(attacker);
                if (ffa == null) return;

                attackerStats = ffa.getStatistics().get(attacker);
                defenderStats = ffa.getStatistics().get(defender);
                break;
        }

        if (attackerStats == null || attackerStats.isSet()) {
            return;
        }

        BukkitRunnable task = hitRunnable(attacker, attackerStats, defender, defenderStats);
        task.runTaskAsynchronously(ZonePractice.getInstance());
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onPotionSplash(PotionSplashEvent e) {
        ThrownPotion potion = e.getPotion();
        if (!(potion.getShooter() instanceof Player player)) {
            return;
        }

        Profile profile = ProfileManager.getInstance().getProfile(player);

        Statistic statistic = null;
        switch (profile.getStatus()) {
            case MATCH:
                Match match = MatchManager.getInstance().getLiveMatchByPlayer(player);
                if (match == null) {
                    return;
                }

                statistic = match.getCurrentStat(player);
                break;
            case FFA:
                FFA ffa = FFAManager.getInstance().getFFAByPlayer(player);
                if (ffa == null) {
                    return;
                }

                statistic = ffa.getStatistics().get(player);
                break;
        }

        if (statistic == null || statistic.isSet()) {
            return;
        }

        // Check if the potion is a health potion
        if (isHealthPotion(potion)) {
            statistic.setPotionThrown(statistic.getPotionThrown() + 1);

            if (!e.getAffectedEntities().contains(player)) {
                statistic.setPotionMissed(statistic.getPotionMissed() + 1);
            }
        }
    }

    private static boolean isHealthPotion(ThrownPotion potion) {
        for (PotionEffect potionEffect : potion.getEffects()) {
            if (potionEffect.getType().equals(PotionEffectType.INSTANT_HEALTH)) {
                return true;
            }
        }
        return false;
    }
}
