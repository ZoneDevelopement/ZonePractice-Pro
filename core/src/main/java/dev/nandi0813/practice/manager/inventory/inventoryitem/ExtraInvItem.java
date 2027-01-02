package dev.nandi0813.practice.manager.inventory.inventoryitem;

import dev.nandi0813.practice.manager.inventory.InventoryManager;
import org.bukkit.entity.Player;

public class ExtraInvItem extends InvItem {

    public ExtraInvItem(String path, boolean visible) {
        super(path, player -> runCommand(path, player), player -> visible);
    }

    private static void runCommand(String path, Player player) {
        String command = InventoryManager.getInstance().getString(path + ".COMMAND");
        if (command == null) return;

        command = command.trim();
        if (command.isEmpty()) return;

        if (command.startsWith("/")) {
            command = command.substring(1);
        }

        player.performCommand(command.replace("%player%", player.getName()));
    }
}
