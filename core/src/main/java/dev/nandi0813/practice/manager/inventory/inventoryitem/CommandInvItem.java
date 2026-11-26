package dev.nandi0813.practice.manager.inventory.inventoryitem;

import org.bukkit.entity.Player;

public class CommandInvItem extends InvItem {

    private final String command;

    public CommandInvItem(String path, String command) {
        super(getItemStack(path + ".ITEM"), getInt(path + ".SLOT"));
        this.command = command;
    }

    @Override
    public void handleClickEvent(Player player) {
        player.performCommand(command);
    }
}
