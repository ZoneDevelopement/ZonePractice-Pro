package dev.nandi0813.practice.manager.gui.guis;

import dev.nandi0813.practice.manager.api.HotbarItemRegistryImpl;
import dev.nandi0813.practice.manager.backend.GUIFile;
import dev.nandi0813.practice.manager.gui.GUI;
import dev.nandi0813.practice.manager.gui.GUIType;
import dev.nandi0813.practice.manager.inventory.InventoryManager;
import dev.nandi0813.practice.manager.inventory.inventoryitem.InvItem;
import dev.nandi0813.practice.util.Common;
import dev.nandi0813.practice.util.InventoryUtil;
import org.bukkit.GameMode;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

/**
 * Hotbar items of a match spectator in Minecraft's spectator mode, where items can't be used directly.
 */
public class SpectatorItemsGui extends GUI {

    private static final String GUI_PATH = "GUIS.SPECTATOR-ITEMS";

    private final Player player;

    public SpectatorItemsGui(Player player) {
        super(GUIType.Spectator_Items);

        this.player = player;

        this.gui.put(1, InventoryUtil.createInventory(GUIFile.getString(GUI_PATH + ".TITLE"), 1));

        build();
    }

    @Override
    public void build() {
        Inventory inventory = this.gui.get(1);

        for (int slot = 0; slot < 9; slot++) {
            ItemStack item = player.getInventory().getItem(slot);
            if (item == null || item.getType().isAir()) continue;

            inventory.setItem(slot, item.clone());
        }
    }

    // A new gui is built on every open, so there is nothing to update here.
    @Override
    public void update() {}

    @Override
    public void open(Player player, int page) {
        if (player.getGameMode() == GameMode.SPECTATOR) {
            // The server ignores inventory clicks from spectator mode, so menus are used in adventure mode.
            player.setGameMode(GameMode.ADVENTURE);
            player.setAllowFlight(true);
            player.setFlying(true);
        }

        super.open(player, page);
    }

    @Override
    public void handleClickEvent(InventoryClickEvent e) {
        e.setCancelled(true);

        Player clicker = (Player) e.getWhoClicked();
        int slot = e.getRawSlot();
        if (slot < 0 || slot >= 9) return;

        ItemStack item = clicker.getInventory().getItem(slot);
        if (item == null || item.getType().isAir()) return;

        clicker.closeInventory();
        if (HotbarItemRegistryImpl.getInstance().handleUse(clicker, item)) return;

        dev.nandi0813.practice.manager.inventory.Inventory inventory =
                InventoryManager.getInstance().getPlayerInventory(clicker);
        if (inventory == null) return;

        InvItem invItem = inventory.getHoldItem(Common.getItemDisplayName(item), item.getType(), slot);
        if (invItem != null) invItem.handleClickEvent(clicker);
    }
}
