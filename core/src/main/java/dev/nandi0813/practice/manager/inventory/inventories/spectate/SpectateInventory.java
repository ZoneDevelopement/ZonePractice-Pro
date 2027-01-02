package dev.nandi0813.practice.manager.inventory.inventories.spectate;

import dev.nandi0813.practice.manager.inventory.Inventory;
import dev.nandi0813.practice.manager.inventory.inventoryitem.InvItem;
import dev.nandi0813.practice.util.playerutil.PlayerUtil;
import java.util.List;
import org.bukkit.entity.Player;

public class SpectateInventory extends Inventory {

    public SpectateInventory(InventoryType type, List<InvItem> items) {
        super(type, items);
    }

    @Override
    protected void set(Player player) {
        PlayerUtil.clearPlayer(player, true, true, false);
        super.set(player);
    }
}
