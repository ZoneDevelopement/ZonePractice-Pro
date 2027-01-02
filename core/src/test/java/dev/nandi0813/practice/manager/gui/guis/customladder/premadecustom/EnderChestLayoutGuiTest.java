package dev.nandi0813.practice.manager.gui.guis.customladder.premadecustom;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.nandi0813.practice.manager.fight.match.util.CustomKit;
import dev.nandi0813.practice.manager.ladder.abstraction.normal.NormalLadder;
import dev.nandi0813.practice.manager.ladder.enums.LadderType;
import dev.nandi0813.practice.manager.ladder.enums.WeightClassType;
import dev.nandi0813.practice.testkit.Fixtures;
import dev.nandi0813.practice.testkit.PluginTestBase;
import org.bukkit.Material;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryAction;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

final class EnderChestLayoutGuiTest extends PluginTestBase {

    @Test
    void bottomInventoryAndShiftClicksAreCancelled() {
        NormalLadder ladder = Fixtures.ladder("EcLayoutGui", LadderType.BASIC, WeightClassType.UNRANKED);
        ItemStack[] defaults = new ItemStack[27];
        defaults[3] = new ItemStack(Material.DIAMOND, 2);
        ladder.getKitData().setEnderChest(defaults);

        PlayerMock player = join("EcLayoutGuiPlayer");
        CustomKit kit = new CustomKit(null, new ItemStack[36], new ItemStack[4], new ItemStack[1]);
        EnderChestLayoutGui gui = new EnderChestLayoutGui(null, kit, ladder);
        gui.open(player);
        tick(2);

        // Raw slot 60 is the player's storage (the top inventory has 27 slots).
        InventoryClickEvent bottom = new InventoryClickEvent(
                player.getOpenInventory(),
                InventoryType.SlotType.CONTAINER,
                60,
                ClickType.LEFT,
                InventoryAction.PICKUP_ALL);
        gui.handleClickEvent(bottom);
        assertTrue(bottom.isCancelled(), "click in the player inventory is cancelled");

        InventoryClickEvent shift = new InventoryClickEvent(
                player.getOpenInventory(),
                InventoryType.SlotType.CONTAINER,
                3,
                ClickType.SHIFT_LEFT,
                InventoryAction.MOVE_TO_OTHER_INVENTORY);
        gui.handleClickEvent(shift);
        assertTrue(shift.isCancelled(), "shift-click is cancelled");

        InventoryClickEvent own = new InventoryClickEvent(
                player.getOpenInventory(),
                InventoryType.SlotType.CONTAINER,
                4,
                ClickType.LEFT,
                InventoryAction.PICKUP_ALL);
        gui.handleClickEvent(own);
        assertFalse(own.isCancelled(), "plain click between own slots is allowed");

        quit(player);
    }
}
