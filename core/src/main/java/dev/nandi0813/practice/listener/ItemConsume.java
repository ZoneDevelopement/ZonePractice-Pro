package dev.nandi0813.practice.listener;

import dev.nandi0813.practice.ZonePractice;
import dev.nandi0813.practice.manager.backend.ConfigManager;
import dev.nandi0813.practice.manager.fight.match.Match;
import dev.nandi0813.practice.manager.fight.match.MatchManager;
import dev.nandi0813.practice.manager.profile.Profile;
import dev.nandi0813.practice.manager.profile.ProfileManager;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerItemConsumeEvent;
import org.bukkit.inventory.ItemStack;

public class ItemConsume implements Listener {

    @EventHandler(ignoreCancelled = true)
    public void onConsume(PlayerItemConsumeEvent e) {
        Player player = e.getPlayer();
        Profile profile = ProfileManager.getInstance().getProfile(player);
        if (profile == null) return;
        ItemStack item = e.getItem();

        switch (profile.getStatus()) {
            case MATCH:
                Match match = MatchManager.getInstance().getLiveMatchByPlayer(player);
                boolean removeInMatch = match != null
                        ? match.isRemoveEmptyBottlesEnabled()
                        : ConfigManager.getConfig().getBoolean("MATCH-SETTINGS.REMOVE-EMPTY-BOTTLE");
                if (item != null && item.getType() == Material.POTION && removeInMatch)
                    Bukkit.getScheduler()
                            .runTaskLater(
                                    ZonePractice.getInstance(),
                                    () -> player.getInventory().remove(Material.GLASS_BOTTLE),
                                    1L);
                break;
            case FFA:
            case EVENT:
                if (item != null
                        && item.getType() == Material.POTION
                        && ConfigManager.getConfig().getBoolean("MATCH-SETTINGS.REMOVE-EMPTY-BOTTLE"))
                    Bukkit.getScheduler()
                            .runTaskLater(
                                    ZonePractice.getInstance(),
                                    () -> player.getInventory().remove(Material.GLASS_BOTTLE),
                                    1L);
                break;
        }
    }
}
