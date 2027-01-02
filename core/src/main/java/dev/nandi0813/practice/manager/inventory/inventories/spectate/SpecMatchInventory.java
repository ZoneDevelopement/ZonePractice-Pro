package dev.nandi0813.practice.manager.inventory.inventories.spectate;

import dev.nandi0813.practice.manager.backend.ConfigManager;
import dev.nandi0813.practice.manager.inventory.Inventory;
import dev.nandi0813.practice.manager.inventory.inventoryitem.HotbarItems;
import dev.nandi0813.practice.manager.profile.ProfileManager;
import dev.nandi0813.practice.manager.profile.enums.ProfileStatus;
import dev.nandi0813.practice.util.playerutil.PlayerUtil;
import org.bukkit.GameMode;
import org.bukkit.entity.Player;

public class SpecMatchInventory extends Inventory {

    private static final double SPECTATOR_SPEED = ConfigManager.getDouble("SPECTATOR-SETTINGS.SPECTATOR-SPEED");

    public SpecMatchInventory() {
        super(InventoryType.SPECTATE_MATCH, HotbarItems.spectateMatch());
    }

    @Override
    protected void set(Player player) {
        PlayerUtil.clearPlayer(player, true, true, false);
        player.setFlySpeed((float) SPECTATOR_SPEED / 10);
        ProfileManager.getInstance().getProfile(player).setStatus(ProfileStatus.SPECTATE);

        super.set(player);

        if (ConfigManager.getString("SPECTATOR-SETTINGS.MATCH-GAMEMODE").equalsIgnoreCase("SPECTATOR")) {
            player.setGameMode(GameMode.SPECTATOR);
        }
    }
}
