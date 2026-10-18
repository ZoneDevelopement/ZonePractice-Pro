package dev.nandi0813.practice.manager.inventory.inventoryitem.spectatoritems.spectatormodeitems.Match;

import dev.nandi0813.practice.manager.inventory.InventoryManager;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/** The Fighters item given to players eliminated from a party match that keeps going. */
public final class EliminatedTargetsItem {

    private static final String PATH = "SPECTATOR.MATCH.ELIMINATED-TARGETS";

    private EliminatedTargetsItem() {}

    private static ItemStack getItem() {
        return InventoryManager.getInstance()
                .getGuiItem("SPECTATOR.MATCH.NORMAL.TARGETS.ITEM")
                .get();
    }

    public static void give(Player player) {
        if (!InventoryManager.getInstance().getConfig().getBoolean(PATH + ".ENABLED", true)) return;

        int slot = InventoryManager.getInstance().getConfig().getInt(PATH + ".SLOT", 4);
        player.getInventory().setItem(slot, getItem());
    }

    public static boolean isItem(ItemStack itemStack) {
        return itemStack != null && itemStack.isSimilar(getItem());
    }
}
