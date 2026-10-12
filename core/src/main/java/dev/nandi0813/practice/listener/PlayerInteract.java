package dev.nandi0813.practice.listener;

import dev.nandi0813.practice.manager.backend.ConfigManager;
import dev.nandi0813.practice.manager.profile.Profile;
import dev.nandi0813.practice.manager.profile.ProfileManager;
import dev.nandi0813.practice.manager.profile.enums.ProfileStatus;
import io.papermc.paper.event.player.PlayerFlowerPotManipulateEvent;
import java.util.Objects;
import org.bukkit.Material;
import org.bukkit.attribute.Attribute;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerBedEnterEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;

public class PlayerInteract implements Listener {

    private static final double SOUP_HEAL =
            Math.clamp(ConfigManager.getDouble("MATCH-SETTINGS.SOUP.HEAL", 6.5), 0.0, 20.0);

    @EventHandler
    public void onFlowerPotManipulate(PlayerFlowerPotManipulateEvent e) {
        // Only block taking flowers out of pots; placing flowers remains unchanged.
        if (e.isPlacing()) {
            return;
        }

        Profile profile = ProfileManager.getInstance().getProfile(e.getPlayer());
        if (profile == null) {
            return;
        }

        switch (profile.getStatus()) {
            case MATCH:
            case FFA:
            case EVENT:
                e.setCancelled(true);
                break;
            default:
                break;
        }
    }

    @EventHandler
    public void onSoup(PlayerInteractEvent e) {
        Player player = e.getPlayer();
        Profile profile = ProfileManager.getInstance().getProfile(player);

        if (profile == null) {
            return;
        }

        Action action = e.getAction();
        if (!action.equals(Action.RIGHT_CLICK_BLOCK) && !action.equals(Action.RIGHT_CLICK_AIR)) {
            return;
        }

        ItemStack item = e.getItem();
        if (item == null || !item.getType().equals(Material.MUSHROOM_STEW)) {
            return;
        }

        switch (profile.getStatus()) {
            case MATCH:
            case FFA:
            case EVENT:
                if (player.getFoodLevel() < 20) {
                    e.setCancelled(true);
                    return;
                }

                double health = player.getHealth();
                double maxHealth = Objects.requireNonNull(player.getAttribute(Attribute.MAX_HEALTH))
                        .getValue();
                if (health >= maxHealth) return;

                double newHealth = Math.min(health + SOUP_HEAL, maxHealth);
                consumeUsedSoup(player, e.getHand());
                player.setHealth(newHealth);
                player.updateInventory();
                break;
        }
    }

    private void consumeUsedSoup(Player player, EquipmentSlot hand) {
        if (hand == EquipmentSlot.OFF_HAND) {
            player.getInventory().setItemInOffHand(null);
        } else {
            player.getInventory().setItemInMainHand(null);
        }
    }

    @EventHandler
    public void onPlayerSleep(PlayerInteractEvent e) {
        Player player = e.getPlayer();
        Profile profile = ProfileManager.getInstance().getProfile(player);
        if (profile == null) return;
        if (!e.getAction().equals(Action.RIGHT_CLICK_BLOCK)) return;
        if (player.isSneaking()) return;

        Block block = e.getClickedBlock();
        if (block == null || !block.getType().name().endsWith("_BED")) return;

        if (profile.getStatus() == ProfileStatus.MATCH
                || profile.getStatus() == ProfileStatus.FFA
                || profile.getStatus() == ProfileStatus.EVENT) e.setCancelled(true);
    }

    @EventHandler
    public void onPlayerSleep(PlayerBedEnterEvent e) {
        Profile profile = ProfileManager.getInstance().getProfile(e.getPlayer());
        if (profile != null
                && (profile.getStatus() == ProfileStatus.MATCH
                        || profile.getStatus() == ProfileStatus.FFA
                        || profile.getStatus() == ProfileStatus.EVENT)) {
            e.setCancelled(true);
        }
    }
}
