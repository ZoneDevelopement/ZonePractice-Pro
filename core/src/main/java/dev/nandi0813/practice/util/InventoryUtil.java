package dev.nandi0813.practice.util;

import dev.nandi0813.practice.ZonePractice;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;

public final class InventoryUtil {

    private InventoryUtil() {}

    public static Inventory createInventory(String title, int row) {
        return createInventory(null, title, row);
    }

    public static Inventory createInventory(InventoryHolder holder, String title, int row) {
        Component component = TextCenterUtil.centerTitle(
                ZonePractice.getMiniMessage().deserialize(StringUtil.legacyToMiniMessage(title)));
        return Bukkit.getServer().createInventory(holder, row * 9, component);
    }

    public static ItemStack[] copyContents(ItemStack[] source) {
        if (source == null) {
            return null;
        }

        ItemStack[] copy = source.clone();
        for (int i = 0; i < copy.length; i++) {
            if (copy[i] != null) {
                copy[i] = copy[i].clone();
            }
        }
        return copy;
    }

    public static void fillEmptySlots(Inventory inventory, ItemStack filler) {
        for (int i = 0; i < inventory.getSize(); i++) {
            if (inventory.getItem(i) == null) inventory.setItem(i, filler);
        }
    }
}
