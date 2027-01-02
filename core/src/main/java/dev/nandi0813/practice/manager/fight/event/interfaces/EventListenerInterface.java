package dev.nandi0813.practice.manager.fight.event.interfaces;

import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.ProjectileLaunchEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.*;

/** Event-type specific handling; a type overrides only what it needs. */
public abstract class EventListenerInterface {

    public void onEntityDamage(final Event event, final EntityDamageEvent e) {}

    public void onEntityDamageByEntity(final Event event, final EntityDamageByEntityEvent e) {}

    public void onProjectileLaunch(final Event event, final ProjectileLaunchEvent e) {}

    public void onPlayerQuit(final Event event, final PlayerQuitEvent e) {}

    public void onPlayerMove(final Event event, final PlayerMoveEvent e) {}

    public void onPlayerInteract(final Event event, final PlayerInteractEvent e) {}

    public void onPlayerEggThrow(final Event event, final PlayerEggThrowEvent e) {}

    public void onPlayerDropItem(final Event event, final PlayerDropItemEvent e) {}

    public void onInventoryClick(final Event event, final InventoryClickEvent e) {}
}
