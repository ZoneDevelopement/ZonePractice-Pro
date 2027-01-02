package dev.nandi0813.practice.manager.fight.event;

import dev.nandi0813.practice.manager.backend.ConfigManager;
import dev.nandi0813.practice.manager.backend.LanguageManager;
import dev.nandi0813.practice.manager.fight.event.enums.EventStatus;
import dev.nandi0813.practice.manager.fight.event.events.duel.brackets.Brackets;
import dev.nandi0813.practice.manager.fight.event.events.ffa.lms.LMS;
import dev.nandi0813.practice.manager.fight.event.events.onevsall.tnttag.TNTTag;
import dev.nandi0813.practice.manager.fight.event.interfaces.Event;
import dev.nandi0813.practice.manager.fight.event.interfaces.EventListenerInterface;
import dev.nandi0813.practice.manager.fight.event.util.EventUtil;
import dev.nandi0813.practice.manager.fight.util.BlockUtil;
import dev.nandi0813.practice.manager.fight.util.ListenerUtil;
import dev.nandi0813.practice.manager.fight.util.PlayerUtil;
import dev.nandi0813.practice.manager.profile.Profile;
import dev.nandi0813.practice.manager.profile.ProfileManager;
import dev.nandi0813.practice.manager.profile.enums.ProfileStatus;
import dev.nandi0813.practice.util.Common;
import dev.nandi0813.practice.util.StringUtil;
import dev.nandi0813.practice.util.cooldown.CooldownObject;
import dev.nandi0813.practice.util.cooldown.EnderpearlRunnable;
import dev.nandi0813.practice.util.cooldown.PlayerCooldown;
import org.bukkit.entity.EnderPearl;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.*;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.*;
import org.bukkit.inventory.ItemStack;

public class EventListener implements Listener {

    private final EventManager eventManager;

    public EventListener(EventManager eventManager) {
        this.eventManager = eventManager;
    }

    private static boolean isInEvent(Player player) {
        Profile profile = ProfileManager.getInstance().getProfile(player);
        return profile != null && profile.getStatus().equals(ProfileStatus.EVENT);
    }

    /** The event the source is playing in, or null when it is not a player in an event. */
    private Event getEvent(Object source) {
        return source instanceof Player player && isInEvent(player) ? eventManager.getEventByPlayer(player) : null;
    }

    private EventListenerInterface listenerOf(Event event) {
        return eventManager.getEventListeners().get(event.getType());
    }

    @EventHandler
    public void onTrackerUse(PlayerInteractEvent e) {
        if (!e.getAction().equals(Action.RIGHT_CLICK_AIR) && !e.getAction().equals(Action.RIGHT_CLICK_BLOCK)) {
            return;
        }

        Player player = e.getPlayer();
        Event event = getEvent(player);
        if (event == null || !event.getStatus().equals(EventStatus.LIVE)) {
            return;
        }

        ItemStack item = PlayerUtil.getItemInUse(player, EventManager.PLAYER_TRACKER.getType());
        if (item == null || !item.equals(EventManager.PLAYER_TRACKER)) {
            return;
        }

        e.setCancelled(true);
        EventUtil.sendCompassTracker(player);
    }

    @EventHandler
    public void onBlockBreak(BlockBreakEvent e) {
        Player player = e.getPlayer();

        if (!isInEvent(player)) {
            return;
        }

        Event event = EventManager.getInstance().getEventByPlayer(player);
        // Only blocks placed during the event may go; arena blocks stay.
        if (event != null
                && event.isBuild()
                && event.getStatus().equals(EventStatus.LIVE)
                && ListenerUtil.handlePlacedInFightBlock(e.getBlock(), e)) return;
        e.setCancelled(true);
    }

    @EventHandler
    public void onBlockPlace(BlockPlaceEvent e) {
        Player player = e.getPlayer();

        if (!isInEvent(player)) {
            return;
        }

        Event event = EventManager.getInstance().getEventByPlayer(player);
        if (event != null
                && event.isBuild()
                && event.getStatus().equals(EventStatus.LIVE)
                && event.getCuboid().contains(e.getBlockPlaced().getLocation())) return;
        e.setCancelled(true);
    }

    @EventHandler
    public void onHunger(FoodLevelChangeEvent e) {
        Event event = getEvent(e.getEntity());
        if (event != null && !(event instanceof Brackets) && !(event instanceof LMS)) {
            e.setFoodLevel(20);
        }
    }

    @EventHandler
    public void onEnderPearlLaunch(ProjectileLaunchEvent e) {
        if (!(e.getEntity() instanceof EnderPearl enderPearl)) {
            return;
        }

        if (!(enderPearl.getShooter() instanceof Player player)) {
            return;
        }

        Event event = EventManager.getInstance().getEventByPlayer(player);
        if (event == null) {
            return;
        }

        if (!event.getStatus().equals(EventStatus.LIVE)) {
            e.setCancelled(true);
        } else {
            int duration = ConfigManager.getInt("EVENT.ENDERPEARL-COOLDOWN");
            if (duration <= 0) return;

            if (!PlayerCooldown.isActive(player, CooldownObject.ENDER_PEARL)) {
                EnderpearlRunnable enderPearlCountdown = new EnderpearlRunnable(player, duration);
                enderPearlCountdown.begin();
            } else {
                e.setCancelled(true);

                Common.sendMMMessage(
                        player,
                        StringUtil.replaceSecondString(
                                LanguageManager.getString("EVENT.ENDERPEARL-COOLDOWN"),
                                PlayerCooldown.getLeftInDouble(player, CooldownObject.ENDER_PEARL)));
                player.updateInventory();
            }
        }
    }

    @EventHandler
    public void onEntityExplode(EntityExplodeEvent e) {
        Entity entity = e.getEntity();

        if (BlockUtil.hasMetadata(entity, TNTTag.TNT_TAG_TNT_METADATA)) {
            e.blockList().clear();
        }
    }

    /**
     * Event listeners interface
     */
    @EventHandler
    public void onDamage(EntityDamageEvent e) {
        Event event = getEvent(e.getEntity());
        if (event != null) listenerOf(event).onEntityDamage(event, e);
    }

    @EventHandler
    public void onEntityDamageByEntity(EntityDamageByEntityEvent e) {
        Event event = getEvent(e.getEntity());
        if (event != null) listenerOf(event).onEntityDamageByEntity(event, e);
    }

    @EventHandler
    public void onProjectileLaunch(ProjectileLaunchEvent e) {
        Event event = getEvent(e.getEntity().getShooter());
        if (event != null) listenerOf(event).onProjectileLaunch(event, e);
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent e) {
        Player player = e.getPlayer();
        Profile profile = ProfileManager.getInstance().getProfile(player);
        if (profile == null) return;

        if (profile.getStatus().equals(ProfileStatus.QUEUE)) {
            Event event = eventManager.getEventByPlayer(player);
            if (event != null && event.getStatus().equals(EventStatus.COLLECTING)) {
                event.removePlayer(player, true);
            }
            return;
        }

        Event event = getEvent(player);
        if (event != null) listenerOf(event).onPlayerQuit(event, e);
    }

    @EventHandler
    public void onPlayerMove(PlayerMoveEvent e) {
        Event event = getEvent(e.getPlayer());
        if (event != null) listenerOf(event).onPlayerMove(event, e);
    }

    @EventHandler
    public void onPlayerEggThrow(PlayerEggThrowEvent e) {
        Event event = getEvent(e.getPlayer());
        if (event != null) listenerOf(event).onPlayerEggThrow(event, e);
    }

    @EventHandler
    public void onPlayerDropItem(PlayerDropItemEvent e) {
        Event event = getEvent(e.getPlayer());
        if (event == null) {
            return;
        }

        listenerOf(event).onPlayerDropItem(event, e);

        if (!e.isCancelled()) {
            event.getFightChange().addEntityChange(e.getItemDrop());
        }
    }

    @EventHandler
    public void onPlayerInteract(PlayerInteractEvent e) {
        Event event = getEvent(e.getPlayer());
        if (event != null) listenerOf(event).onPlayerInteract(event, e);
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent e) {
        Event event = getEvent(e.getWhoClicked());
        if (event != null) listenerOf(event).onInventoryClick(event, e);
    }
}
