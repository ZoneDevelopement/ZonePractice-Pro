package dev.nandi0813.practice.util;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.nandi0813.practice.testkit.PluginTestBase;
import org.bukkit.Material;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

final class KitDataTest extends PluginTestBase {

    @Test
    void loadingAnEmptyKitClearsTheInventory() {
        PlayerMock player = join("KitEmpty");
        player.getInventory().addItem(new ItemStack(Material.STONE));
        player.getInventory().setHelmet(new ItemStack(Material.IRON_HELMET));

        KitData kitData = new KitData();
        assertDoesNotThrow(() -> kitData.loadKitData(player, false));

        assertTrue(player.getInventory().isEmpty());
        assertNull(player.getInventory().getHelmet());
        quit(player);
    }

    @Test
    void enderChestSurvivesSaveAndLoad() {
        KitData kitData = new KitData();
        assertFalse(kitData.hasEnderChest());

        ItemStack[] enderChest = new ItemStack[27];
        enderChest[13] = new ItemStack(Material.DIAMOND, 5);
        kitData.setEnderChest(enderChest);
        assertTrue(kitData.hasEnderChest());

        YamlConfiguration config = new YamlConfiguration();
        kitData.saveData(config, "kit");

        KitData loaded = new KitData();
        loaded.getData(config, "kit");
        assertEquals(27, loaded.getEnderChest().length);
        assertEquals(Material.DIAMOND, loaded.getEnderChest()[13].getType());
        assertEquals(5, loaded.getEnderChest()[13].getAmount());
    }

    @Test
    void copyConstructorClonesEnderChest() {
        KitData kitData = new KitData();
        ItemStack[] enderChest = new ItemStack[27];
        enderChest[0] = new ItemStack(Material.ENDER_PEARL, 2);
        kitData.setEnderChest(enderChest);

        KitData copy = new KitData(kitData);
        assertNotSame(kitData.getEnderChest(), copy.getEnderChest());
        assertNotNull(copy.getEnderChest()[0]);
        assertEquals(Material.ENDER_PEARL, copy.getEnderChest()[0].getType());
        copy.getEnderChest()[0] = null;
        assertNotNull(kitData.getEnderChest()[0]);
    }
}
