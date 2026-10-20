package dev.nandi0813.practice.util;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.nandi0813.practice.testkit.PluginTestBase;
import org.bukkit.Material;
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
}
