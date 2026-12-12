package dev.nandi0813.practice.manager.gui.setup.ladder.laddersettings;

import static org.junit.jupiter.api.Assertions.assertEquals;

import dev.nandi0813.practice.manager.ladder.abstraction.normal.NormalLadder;
import dev.nandi0813.practice.manager.ladder.enums.LadderType;
import dev.nandi0813.practice.manager.ladder.enums.WeightClassType;
import dev.nandi0813.practice.testkit.Fixtures;
import dev.nandi0813.practice.testkit.PluginTestBase;
import org.bukkit.Material;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

final class EnderChestSetupGuiTest extends PluginTestBase {

    @Test
    void closingTheGuiSavesTheChestSlotsToTheLadder() {
        NormalLadder ladder = Fixtures.ladder("EcSetupGui", LadderType.BASIC, WeightClassType.UNRANKED);
        // Fixtures enable the ladder, and the GUI only saves while the ladder is disabled
        ladder.setEnabled(false);

        PlayerMock player = join("EcSetupGuiPlayer");
        EnderChestSetupGui gui = new EnderChestSetupGui(ladder);
        gui.open(player);
        tick(2);

        player.getOpenInventory().getTopInventory().setItem(5, new ItemStack(Material.DIAMOND, 2));
        gui.handleCloseEvent(new InventoryCloseEvent(player.getOpenInventory()));

        ItemStack saved = ladder.getKitData().getEnderChest()[5];
        assertEquals(Material.DIAMOND, saved.getType());
        assertEquals(2, saved.getAmount());

        quit(player);
    }
}
