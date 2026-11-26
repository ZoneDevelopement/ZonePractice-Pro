package dev.nandi0813.practice.listener;

import dev.nandi0813.practice.ZonePractice;
import dev.nandi0813.practice.manager.backend.ConfigManager;
import dev.nandi0813.practice.manager.inventory.InventoryManager;
import dev.nandi0813.practice.manager.profile.Profile;
import dev.nandi0813.practice.manager.profile.ProfileManager;
import dev.nandi0813.practice.manager.profile.enums.ProfileStatus;
import dev.nandi0813.practice.manager.server.ServerManager;
import dev.nandi0813.practice.manager.server.WorldEnum;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerRespawnEvent;

public class LobbyRespawn implements Listener {

    @EventHandler(priority = EventPriority.MONITOR)
    public void onRespawn(PlayerRespawnEvent e) {
        if (!ConfigManager.getBoolean("PLAYER.LOBBY-INVENTORY-ON-RESPAWN")) return;
        Location lobby = ServerManager.getLobby();
        // Lobby world can be null if it was not loaded at startup.
        if (lobby == null
                || lobby.getWorld() == null
                || !lobby.getWorld().equals(e.getRespawnLocation().getWorld())) return;

        Player player = e.getPlayer();
        // Runs a tick later: the inventory set during the respawn event is overwritten by the respawn itself.
        Bukkit.getScheduler().runTask(ZonePractice.getInstance(), () -> {
            Profile profile = ProfileManager.getInstance().getProfile(player);
            // OFFLINE: ServerManager sets it when the player went to a non-practice world.
            if (!player.isOnline()
                    || profile == null
                    || (profile.getStatus() != ProfileStatus.LOBBY && profile.getStatus() != ProfileStatus.OFFLINE))
                return;
            InventoryManager.getInstance().setLobbyInventory(player, false);
            ServerManager.getInstance().getInWorld().put(player, WorldEnum.LOBBY);
        });
    }
}
