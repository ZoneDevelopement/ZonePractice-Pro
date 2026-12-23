package dev.nandi0813.practice.manager.fight.match.util;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.nandi0813.practice.testkit.PluginTestBase;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.Test;

final class CustomKitSameItemsTest extends PluginTestBase {

    private static ItemStack[] defaults() {
        ItemStack[] items = new ItemStack[27];
        items[3] = new ItemStack(Material.DIAMOND, 2);
        items[5] = new ItemStack(Material.GOLD_INGOT, 1);
        return items;
    }

    @Test
    void sameItemsInDifferentSlotsMatch() {
        ItemStack[] layout = new ItemStack[27];
        layout[0] = new ItemStack(Material.GOLD_INGOT, 1);
        layout[20] = new ItemStack(Material.DIAMOND, 2);

        assertTrue(CustomKit.sameItems(layout, defaults()));
    }

    @Test
    void missingItemDoesNotMatch() {
        ItemStack[] layout = new ItemStack[27];
        layout[0] = new ItemStack(Material.GOLD_INGOT, 1);

        assertFalse(CustomKit.sameItems(layout, defaults()));
    }

    @Test
    void extraItemDoesNotMatch() {
        ItemStack[] layout = defaults().clone();
        layout[9] = new ItemStack(Material.EMERALD, 1);

        assertFalse(CustomKit.sameItems(layout, defaults()));
    }

    @Test
    void differentAmountDoesNotMatch() {
        ItemStack[] layout = defaults().clone();
        layout[3] = new ItemStack(Material.DIAMOND, 1);

        assertFalse(CustomKit.sameItems(layout, defaults()));
    }

    @Test
    void nullLayoutDoesNotMatch() {
        assertFalse(CustomKit.sameItems(null, defaults()));
    }
}
