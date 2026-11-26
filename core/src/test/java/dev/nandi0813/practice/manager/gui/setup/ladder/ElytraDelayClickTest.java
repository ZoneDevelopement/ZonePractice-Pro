package dev.nandi0813.practice.manager.gui.setup.ladder;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.nandi0813.practice.manager.gui.setup.ladder.laddersettings.InventoryGui;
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
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

final class ElytraDelayClickTest extends PluginTestBase {

    @Test
    void shiftRightRaisesAndShiftLeftLowers() {
        Fixture f = open("ElytraClickRaise", false);
        f.inventory().setItem(5, new ItemStack(Material.ELYTRA));

        InventoryClickEvent first = click(f, 5, ClickType.SHIFT_RIGHT);
        click(f, 5, ClickType.SHIFT_RIGHT);
        assertEquals(2, f.ladder().getElytraStartDelay());
        assertTrue(first.isCancelled());

        click(f, 5, ClickType.SHIFT_LEFT);
        assertEquals(1, f.ladder().getElytraStartDelay());

        quit(f.player());
    }

    @Test
    void staysInRange() {
        Fixture f = open("ElytraClickRange", false);
        f.inventory().setItem(5, new ItemStack(Material.ELYTRA));

        click(f, 5, ClickType.SHIFT_LEFT);
        assertEquals(0, f.ladder().getElytraStartDelay());

        f.ladder().setElytraStartDelay(30);
        click(f, 5, ClickType.SHIFT_RIGHT);
        assertEquals(30, f.ladder().getElytraStartDelay());

        quit(f.player());
    }

    @Test
    void worksOnArmorSlot() {
        Fixture f = open("ElytraClickArmor", false);
        f.inventory().setItem(52, new ItemStack(Material.ELYTRA));

        click(f, 52, ClickType.SHIFT_RIGHT);
        assertEquals(1, f.ladder().getElytraStartDelay());

        quit(f.player());
    }

    @Test
    void otherItemIgnored() {
        Fixture f = open("ElytraClickStone", false);
        f.inventory().setItem(6, new ItemStack(Material.STONE));

        click(f, 6, ClickType.SHIFT_RIGHT);
        assertEquals(0, f.ladder().getElytraStartDelay());

        quit(f.player());
    }

    @Test
    void plainLeftClickDoesNotChangeDelay() {
        Fixture f = open("ElytraClickLeft", false);
        f.inventory().setItem(5, new ItemStack(Material.ELYTRA));

        InventoryClickEvent event = click(f, 5, ClickType.LEFT);
        assertEquals(0, f.ladder().getElytraStartDelay());
        assertFalse(event.isCancelled());

        quit(f.player());
    }

    @Test
    void enabledLadderBlocked() {
        Fixture f = open("ElytraClickEnabled", true);
        f.inventory().setItem(5, new ItemStack(Material.ELYTRA));

        InventoryClickEvent event = click(f, 5, ClickType.SHIFT_RIGHT);
        assertEquals(0, f.ladder().getElytraStartDelay());
        assertTrue(event.isCancelled());

        quit(f.player());
    }

    private static Fixture open(String name, boolean enabled) {
        NormalLadder ladder = Fixtures.ladder(name, LadderType.BASIC, WeightClassType.UNRANKED);
        ladder.setEnabled(enabled);
        InventoryGui gui = new InventoryGui(ladder);
        PlayerMock player = join(name);
        gui.open(player);
        return new Fixture(ladder, gui, player, player.getOpenInventory().getTopInventory());
    }

    private static InventoryClickEvent click(Fixture f, int slot, ClickType type) {
        InventoryClickEvent event = new InventoryClickEvent(
                f.player().getOpenInventory(),
                InventoryType.SlotType.CONTAINER,
                slot,
                type,
                type.isShiftClick() ? InventoryAction.MOVE_TO_OTHER_INVENTORY : InventoryAction.PICKUP_ALL);
        f.gui().handleClickEvent(event);
        return event;
    }

    private record Fixture(NormalLadder ladder, InventoryGui gui, PlayerMock player, Inventory inventory) {}
}
