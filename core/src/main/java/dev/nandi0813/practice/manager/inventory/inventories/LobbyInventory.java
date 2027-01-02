package dev.nandi0813.practice.manager.inventory.inventories;

import dev.nandi0813.practice.manager.inventory.Inventory;
import dev.nandi0813.practice.manager.inventory.inventoryitem.HotbarItems;
import dev.nandi0813.practice.manager.inventory.inventoryitem.InvItem;
import dev.nandi0813.practice.manager.inventory.inventoryitem.lobbyitems.RematchInvItem;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

public class LobbyInventory extends Inventory {

    public LobbyInventory() {
        super(InventoryType.LOBBY, HotbarItems.lobby());
    }

    public void addRematchItem(Player player, Player opponent) {
        addRematchItem(player, opponent, opponent != null ? opponent.getName() : "");
    }

    public void addRematchItem(Player player, String opponentName) {
        addRematchItem(player, null, opponentName);
    }

    private void addRematchItem(Player player, Player opponent, String opponentName) {
        RematchInvItem rematchInvItem = getRematchInvItem();
        if (rematchInvItem == null) return;

        ItemStack item = rematchInvItem.createItem(opponent, opponentName);
        if (item == null) return;

        player.getInventory().setItem(rematchInvItem.getSlot(), item);
    }

    public void removeRematchItem(Player player) {
        InvItem invItem = getRematchInvItem();
        if (invItem == null) return;

        int slot = invItem.getSlot();
        if (slot < 0) return;

        ItemStack current = player.getInventory().getItem(slot);
        if (current == null || current.getType() == Material.AIR) return;

        // Only clear the slot if the current item is still the rematch item.
        if (RematchInvItem.isRematchItem(current)) {
            player.getInventory().setItem(slot, null);
            player.updateInventory();
        }
    }

    public InvItem getRematchHoldItem(ItemStack item) {
        return RematchInvItem.isRematchItem(item) ? getRematchInvItem() : null;
    }

    private RematchInvItem getRematchInvItem() {
        for (InvItem invItem : invItems)
            if (invItem instanceof RematchInvItem rematchInvItem && invItem.getSlot() != -1) return rematchInvItem;
        return null;
    }
}
