package dev.nandi0813.practice.manager.spectator;

import dev.nandi0813.practice.ZonePractice;
import dev.nandi0813.practice.manager.backend.ConfigManager;
import dev.nandi0813.practice.manager.fight.match.Match;
import dev.nandi0813.practice.manager.fight.match.MatchManager;
import dev.nandi0813.practice.manager.fight.match.enums.MatchStatus;
import dev.nandi0813.practice.manager.fight.match.enums.MatchType;
import dev.nandi0813.practice.manager.gui.guis.SpectatorItemsGui;
import dev.nandi0813.practice.manager.gui.guis.SpectatorTargetsGui;
import dev.nandi0813.practice.manager.inventory.inventoryitem.spectatoritems.spectatormodeitems.Match.EliminatedTargetsItem;
import dev.nandi0813.practice.manager.profile.Profile;
import dev.nandi0813.practice.manager.profile.ProfileManager;
import dev.nandi0813.practice.manager.profile.enums.ProfileStatus;
import dev.nandi0813.practice.util.Cuboid;
import dev.nandi0813.practice.util.interfaces.Spectatable;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.*;
import org.bukkit.event.hanging.HangingBreakByEntityEvent;
import org.bukkit.event.inventory.CraftItemEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.event.player.*;
import org.bukkit.event.vehicle.VehicleDamageEvent;
import org.bukkit.event.vehicle.VehicleDestroyEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.projectiles.ProjectileSource;

public class SpectatorListener implements Listener {

    private static final long DOUBLE_SNEAK_MILLIS = 400L;
    private final Map<UUID, Long> lastSneaks = new HashMap<>();

    /**
     * Spectator restrictions apply to:
     * - real spectator profiles,
     * - Bukkit spectator game mode,
     * - dead or temp-dead players still inside active matches.
     */
    private boolean hasSpectatorRestrictions(Player player) {
        if (player.getGameMode() == GameMode.SPECTATOR) {
            return true;
        }

        Profile profile = ProfileManager.getInstance().getProfile(player);
        if (profile == null) {
            return false;
        }

        if (profile.getStatus() == ProfileStatus.SPECTATE) {
            return true;
        }

        if (profile.getStatus() != ProfileStatus.MATCH) {
            return false;
        }

        Match match = MatchManager.getInstance().getLiveMatchByPlayer(player);
        if (match == null) {
            return false;
        }

        if (match.getType().equals(MatchType.DUEL)) {
            return false;
        }

        if (match.getStatus().equals(MatchStatus.END)) {
            return false;
        }

        return match.getCurrentStat(player).isSet() || match.getCurrentRound().getTempKill(player) != null;
    }

    private void ensureSpectatorFlight(Player player) {
        if (!hasSpectatorRestrictions(player)) {
            return;
        }

        if (!player.getAllowFlight()) {
            player.setAllowFlight(true);
        }

        if (!player.isFlying()) {
            player.setFlying(true);
        }
    }

    @EventHandler
    public void onEntityDamageByEntity(EntityDamageByEntityEvent e) {
        if (e.getDamager() instanceof Player attacker && hasSpectatorRestrictions(attacker)) {
            e.setCancelled(true);
        }
    }

    @EventHandler
    public void onEntityDamage(EntityDamageEvent e) {
        if (e.getEntity() instanceof Player player) {
            if (hasSpectatorRestrictions(player)) {
                e.setCancelled(true);
            }
        }
    }

    @EventHandler
    public void onVehicleDamage(VehicleDamageEvent e) {
        if (e.getAttacker() instanceof Player attacker && hasSpectatorRestrictions(attacker)) {
            e.setCancelled(true);
        }
    }

    @EventHandler
    public void onVehicleDestroy(VehicleDestroyEvent e) {
        if (e.getAttacker() instanceof Player attacker && hasSpectatorRestrictions(attacker)) {
            e.setCancelled(true);
        }
    }

    @EventHandler
    public void onHangingBreakByEntity(HangingBreakByEntityEvent e) {
        if (e.getRemover() instanceof Player remover && hasSpectatorRestrictions(remover)) {
            e.setCancelled(true);
        }
    }

    @EventHandler
    public void onPlayerInteract(PlayerInteractEvent e) {
        if (!hasSpectatorRestrictions(e.getPlayer())) return;

        e.setCancelled(true);
        openEliminatedTargets(e);
    }

    private void openEliminatedTargets(PlayerInteractEvent e) {
        if (e.getHand() != EquipmentSlot.HAND) return;
        if (e.getAction() != Action.RIGHT_CLICK_AIR && e.getAction() != Action.RIGHT_CLICK_BLOCK) return;
        if (!EliminatedTargetsItem.isItem(e.getItem())) return;

        Player player = e.getPlayer();
        Profile profile = ProfileManager.getInstance().getProfile(player);
        if (profile == null || profile.getStatus() != ProfileStatus.MATCH) return;

        Match match = MatchManager.getInstance().getLiveMatchByPlayer(player);
        if (match == null || match.getLivingPlayers().contains(player)) return;

        new SpectatorTargetsGui(match).open(player);
    }

    @EventHandler
    public void onPlayerInteractEntity(PlayerInteractEntityEvent e) {
        if (hasSpectatorRestrictions(e.getPlayer())) {
            e.setCancelled(true);
        }
    }

    @EventHandler
    public void onPlayerInteractAtEntity(PlayerInteractAtEntityEvent e) {
        if (hasSpectatorRestrictions(e.getPlayer())) {
            e.setCancelled(true);
        }
    }

    @EventHandler
    public void onPlayerTeleport(PlayerTeleportEvent e) {
        Player player = e.getPlayer();

        // Spectator mode's own teleport menu must not leave the watched arena.
        if (e.getCause() == PlayerTeleportEvent.TeleportCause.SPECTATE) {
            Spectatable watched = SpectatorManager.getInstance().getSpectators().get(player);
            if (watched != null && !watched.getCuboid().contains(e.getTo())) {
                e.setCancelled(true);
                return;
            }
        }

        ensureSpectatorFlight(player);

        // The client ignores ability packets sent during a teleport until it has
        // acknowledged the new position, so the flight state has to be re-sent after it.
        ZonePractice plugin = ZonePractice.getInstance();
        if (plugin != null && plugin.isEnabled()) {
            Bukkit.getScheduler().runTask(plugin, () -> ensureSpectatorFlight(player));
            Bukkit.getScheduler()
                    .runTaskLater(
                            plugin,
                            () -> {
                                // Skip if the player is no longer a spectator by the time this runs.
                                if (player.isOnline() && hasSpectatorRestrictions(player)) {
                                    player.setAllowFlight(false);
                                    ensureSpectatorFlight(player);
                                }
                            },
                            2L);
        }
    }

    @EventHandler
    public void onLeaveCuboid(PlayerMoveEvent e) {
        Player player = e.getPlayer();

        Profile profile = ProfileManager.getInstance().getProfile(player);

        if (profile != null && profile.getStatus().equals(ProfileStatus.SPECTATE)) {
            Spectatable spectatable =
                    SpectatorManager.getInstance().getSpectators().get(player);
            if (spectatable != null) {
                if (spectatable.isResetting()
                        && (e.getTo().getX() != e.getFrom().getX()
                                || e.getTo().getZ() != e.getFrom().getZ())) {
                    e.setCancelled(true);
                    return;
                }

                Cuboid cuboid = spectatable.getCuboid();

                if (!cuboid.contains(e.getTo())) player.teleport(spectatable.getSpectatorLocation());
            }
        }
    }

    @EventHandler
    public void onBlockBreak(BlockBreakEvent e) {
        if (hasSpectatorRestrictions(e.getPlayer())) {
            e.setCancelled(true);
        }
    }

    @EventHandler
    public void onBlockPlace(BlockPlaceEvent e) {
        if (hasSpectatorRestrictions(e.getPlayer())) {
            e.setCancelled(true);
        }
    }

    @EventHandler
    public void onBucketEmpty(PlayerBucketEmptyEvent e) {
        if (hasSpectatorRestrictions(e.getPlayer())) {
            e.setCancelled(true);
        }
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent e) {
        Player player = (Player) e.getWhoClicked();
        if (hasSpectatorRestrictions(player)) {
            e.setCancelled(true);
        }
    }

    @EventHandler
    public void onItemDrop(PlayerDropItemEvent e) {
        if (hasSpectatorRestrictions(e.getPlayer())) {
            e.setCancelled(true);
        }
    }

    @EventHandler
    public void onItemPickup(EntityPickupItemEvent e) {
        if (e.getEntity() instanceof Player player && hasSpectatorRestrictions(player)) {
            e.setCancelled(true);
        }
    }

    @EventHandler
    public void onArrowPickup(PlayerPickupArrowEvent e) {
        if (hasSpectatorRestrictions(e.getPlayer())) {
            e.setCancelled(true);
        }
    }

    @EventHandler
    public void onProjectileLaunch(ProjectileLaunchEvent e) {
        ProjectileSource shooter = e.getEntity().getShooter();
        if (shooter instanceof Player player && hasSpectatorRestrictions(player)) {
            e.setCancelled(true);
        }
    }

    @EventHandler
    public void onHunger(FoodLevelChangeEvent e) {
        if (!(e.getEntity() instanceof Player player)) {
            return;
        }

        if (hasSpectatorRestrictions(player)) {
            e.setFoodLevel(20);
        }
    }

    @EventHandler
    public void onCraft(CraftItemEvent e) {
        Player player = (Player) e.getWhoClicked();
        if (hasSpectatorRestrictions(player)) {
            e.setCancelled(true);
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent e) {
        Player player = e.getPlayer();
        Profile profile = ProfileManager.getInstance().getProfile(player);

        if (profile != null && profile.getStatus().equals(ProfileStatus.SPECTATE)) {
            Spectatable spectatable =
                    SpectatorManager.getInstance().getSpectators().get(player);
            if (spectatable != null) spectatable.removeSpectator(player);
        }
    }

    // Double-tapping sneak opens the hotbar items for match spectators in spectator mode.
    @EventHandler
    public void onSpectatorSneak(PlayerToggleSneakEvent e) {
        Player player = e.getPlayer();
        if (!e.isSneaking() || player.getGameMode() != GameMode.SPECTATOR) return;

        Profile profile = ProfileManager.getInstance().getProfile(player);
        if (profile == null || profile.getStatus() != ProfileStatus.SPECTATE) return;
        if (!(SpectatorManager.getInstance().getSpectators().get(player) instanceof Match)) return;

        long now = System.currentTimeMillis();
        Long last = lastSneaks.put(player.getUniqueId(), now);
        if (last != null && now - last <= DOUBLE_SNEAK_MILLIS) {
            lastSneaks.remove(player.getUniqueId());
            new SpectatorItemsGui(player).open(player);
        }
    }

    // Puts spectators back into spectator mode once no menu is open anymore.
    @EventHandler
    public void onSpectatorMenuClose(InventoryCloseEvent e) {
        if (!(e.getPlayer() instanceof Player player)) return;
        if (!ConfigManager.getString("SPECTATOR-SETTINGS.MATCH-GAMEMODE").equalsIgnoreCase("SPECTATOR")) return;

        Bukkit.getScheduler().runTask(ZonePractice.getInstance(), () -> {
            if (!player.isOnline() || player.getGameMode() == GameMode.SPECTATOR) return;
            if (player.getOpenInventory().getType() != InventoryType.CRAFTING) return;

            Profile profile = ProfileManager.getInstance().getProfile(player);
            if (profile == null || profile.getStatus() != ProfileStatus.SPECTATE || profile.isStaffMode()) return;
            if (!(SpectatorManager.getInstance().getSpectators().get(player) instanceof Match)) return;

            player.setGameMode(GameMode.SPECTATOR);
        });
    }

    @EventHandler
    public void onSpectatorQuit(PlayerQuitEvent e) {
        lastSneaks.remove(e.getPlayer().getUniqueId());
    }
}
