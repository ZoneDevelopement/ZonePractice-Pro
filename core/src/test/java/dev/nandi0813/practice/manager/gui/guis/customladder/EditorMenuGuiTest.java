package dev.nandi0813.practice.manager.gui.guis.customladder;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import dev.nandi0813.practice.manager.backend.GUIFile;
import dev.nandi0813.practice.manager.gui.GUI;
import dev.nandi0813.practice.manager.gui.GUIManager;
import dev.nandi0813.practice.manager.gui.GUIType;
import dev.nandi0813.practice.testkit.PluginTestBase;
import org.bukkit.Material;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryAction;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.inventory.Inventory;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

final class EditorMenuGuiTest extends PluginTestBase {

    private static final String BASE = "GUIS.KIT-EDITOR.EDITOR-MENU";

    @AfterEach
    void restoreEditorMenuConfig() {
        GUIFile.getConfig().set(BASE + ".ROWS", 3);
        GUIFile.getConfig().set(BASE + ".ICONS.PREMADE-LADDER.SLOT", 11);
        GUIFile.getConfig().set(BASE + ".ICONS.PLAYER-LADDER.ENABLED", true);
        GUIFile.getConfig().set(BASE + ".ICONS.PLAYER-LADDER.SLOT", 15);
        GUI gui = GUIManager.getInstance().searchGUI(GUIType.CustomLadder_EditorMenu);
        if (gui != null) gui.update();
    }

    @Test
    void customSlotAndHiddenPlayerLadderAreRespected() {
        GUIFile.getConfig().set(BASE + ".ICONS.PREMADE-LADDER.SLOT", 13);
        GUIFile.getConfig().set(BASE + ".ICONS.PLAYER-LADDER.ENABLED", false);
        GUIFile.getConfig().set(BASE + ".ICONS.PLAYER-LADDER.SLOT", 15);

        EditorMenuGui gui = (EditorMenuGui) GUIManager.getInstance().searchGUI(GUIType.CustomLadder_EditorMenu);
        gui.update();

        PlayerMock player = join("EditorMenu1");
        gui.open(player);
        tick(3);

        Inventory top = player.getOpenInventory().getTopInventory();
        assertEquals(Material.GOLDEN_SWORD, top.getItem(13).getType());
        // Old default premade slot (11) and hidden player-ladder slot (15) must hold filler.
        assertEquals(Material.BLACK_STAINED_GLASS_PANE, top.getItem(11).getType());
        assertEquals(Material.BLACK_STAINED_GLASS_PANE, top.getItem(15).getType());

        // Clicking hidden player-ladder slot must not leave the menu.
        click(player, gui, 15);
        tick(3);
        assertSame(gui, GUIManager.getInstance().getOpenGUI().get(player));

        // Clicking configured premade slot (13) opens CustomLadder_Selector.
        click(player, gui, 13);
        tick(3);
        assertSame(
                GUIManager.getInstance().searchGUI(GUIType.CustomLadder_Selector),
                GUIManager.getInstance().getOpenGUI().get(player));

        quit(player);
    }

    @Test
    void enabledPlayerLadderUsesConfiguredSlot() {
        GUIFile.getConfig().set(BASE + ".ICONS.PREMADE-LADDER.SLOT", 10);
        GUIFile.getConfig().set(BASE + ".ICONS.PLAYER-LADDER.ENABLED", true);
        GUIFile.getConfig().set(BASE + ".ICONS.PLAYER-LADDER.SLOT", 16);

        EditorMenuGui gui = (EditorMenuGui) GUIManager.getInstance().searchGUI(GUIType.CustomLadder_EditorMenu);
        gui.update();

        PlayerMock player = join("EditorMenu2");
        gui.open(player);

        Inventory top = player.getOpenInventory().getTopInventory();
        assertEquals(Material.GOLDEN_SWORD, top.getItem(10).getType());
        assertEquals(Material.FIRE_CHARGE, top.getItem(16).getType());
        assertEquals(Material.BLACK_STAINED_GLASS_PANE, top.getItem(11).getType());
        assertEquals(Material.BLACK_STAINED_GLASS_PANE, top.getItem(15).getType());

        quit(player);
    }

    private static void click(PlayerMock player, EditorMenuGui gui, int slot) {
        InventoryClickEvent event = new InventoryClickEvent(
                player.getOpenInventory(),
                InventoryType.SlotType.CONTAINER,
                slot,
                ClickType.LEFT,
                InventoryAction.PICKUP_ALL);
        gui.handleClickEvent(event);
    }
}
