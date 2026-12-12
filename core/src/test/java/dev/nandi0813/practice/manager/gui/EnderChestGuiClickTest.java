package dev.nandi0813.practice.manager.gui;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.nandi0813.practice.manager.fight.match.util.CustomKit;
import dev.nandi0813.practice.manager.gui.guis.customladder.premadecustom.EnderChestLayoutGui;
import dev.nandi0813.practice.manager.gui.setup.ladder.laddersettings.EnderChestSetupGui;
import dev.nandi0813.practice.manager.ladder.abstraction.normal.NormalLadder;
import dev.nandi0813.practice.manager.ladder.enums.LadderType;
import dev.nandi0813.practice.manager.ladder.enums.WeightClassType;
import dev.nandi0813.practice.testkit.Fixtures;
import dev.nandi0813.practice.testkit.PluginTestBase;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryAction;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryType.SlotType;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

final class EnderChestGuiClickTest extends PluginTestBase {

    private PlayerMock player;
    private NormalLadder ladder;

    @BeforeEach
    void setUp() {
        player = join("EnderClickTest");
        ladder = Fixtures.ladder("EnderClick", LadderType.BASIC, WeightClassType.UNRANKED);
        ladder.setEnabled(false);
    }

    @AfterEach
    void tearDown() {
        if (player.isOnline()) quit(player);
    }

    private boolean cancelled(GUI gui, int rawSlot, SlotType slotType, InventoryAction action) {
        gui.open(player);
        tick(3);
        InventoryClickEvent event =
                new InventoryClickEvent(player.getOpenInventory(), slotType, rawSlot, ClickType.LEFT, action);
        GUIManager.getInstance().onInventoryClick(event);
        return event.isCancelled();
    }

    @Test
    void setupGuiAllowsBottomAndChestSlots() {
        EnderChestSetupGui gui = new EnderChestSetupGui(ladder);
        int topSize = gui.getGui().get(1).getSize();

        assertFalse(cancelled(gui, topSize, SlotType.CONTAINER, InventoryAction.PLACE_ALL));
        assertFalse(cancelled(gui, 0, SlotType.CONTAINER, InventoryAction.PICKUP_ALL));
    }

    @Test
    void layoutGuiAllowsOnlyOwnSlots() {
        CustomKit kit = new CustomKit(new ItemStack(org.bukkit.Material.BOOK), new ItemStack[36], new ItemStack[1]);
        EnderChestLayoutGui gui = new EnderChestLayoutGui(new EnderChestSetupGui(ladder), kit, ladder);
        int topSize = gui.getGui().get(1).getSize();

        assertFalse(cancelled(gui, 0, SlotType.CONTAINER, InventoryAction.PICKUP_ALL));
        assertTrue(cancelled(gui, topSize, SlotType.CONTAINER, InventoryAction.PLACE_ALL));
    }
}
