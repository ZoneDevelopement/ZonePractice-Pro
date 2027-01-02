package dev.nandi0813.practice.manager.gui.setup;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.nandi0813.practice.manager.arena.ArenaManager;
import dev.nandi0813.practice.manager.arena.arenas.Arena;
import dev.nandi0813.practice.manager.arena.arenas.FFAArena;
import dev.nandi0813.practice.manager.fight.event.EventManager;
import dev.nandi0813.practice.manager.fight.event.enums.EventType;
import dev.nandi0813.practice.manager.fight.event.interfaces.EventData;
import dev.nandi0813.practice.manager.gui.GUI;
import dev.nandi0813.practice.manager.gui.GUIManager;
import dev.nandi0813.practice.manager.gui.GUIType;
import dev.nandi0813.practice.manager.gui.setup.arena.ArenaGUISetupManager;
import dev.nandi0813.practice.manager.gui.setup.arena.ArenaSummaryGui;
import dev.nandi0813.practice.manager.gui.setup.arena.arenasettings.ffa.FFASettingsGui;
import dev.nandi0813.practice.manager.gui.setup.event.EventSetupManager;
import dev.nandi0813.practice.manager.gui.setup.ladder.LadderSetupManager;
import dev.nandi0813.practice.manager.ladder.abstraction.normal.NormalLadder;
import dev.nandi0813.practice.manager.ladder.enums.LadderType;
import dev.nandi0813.practice.manager.ladder.enums.WeightClassType;
import dev.nandi0813.practice.testkit.Fixtures;
import dev.nandi0813.practice.testkit.PluginTestBase;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryAction;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.inventory.Inventory;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

final class SetupGuiTest extends PluginTestBase {

    private static PlayerMock player;

    @BeforeAll
    static void joinPlayer() {
        player = join("SetupGui");
        player.setOp(true);
    }

    private static void click(GUI gui, int page, int slot, ClickType type) {
        gui.open(player, page);
        tick(3);
        gui.handleClickEvent(new InventoryClickEvent(
                player.getOpenInventory(), InventoryType.SlotType.CONTAINER, slot, type, InventoryAction.PICKUP_ALL));
        tick(3);
    }

    @Test
    void arenaSummaryPagesKeepTopRowAndNavigate() {
        for (int i = 10; i < 47; i++) {
            Arena arena = Fixtures.arena((i % 2 == 0 ? "sg" : "SG") + i);
            ArenaGUISetupManager.getInstance().buildArenaSetupGUIs(arena);
        }
        ArenaSummaryGui gui = (ArenaSummaryGui) GUIManager.getInstance().searchGUI(GUIType.Arena_Summary);
        gui.update();
        tickUntil(() -> gui.getGui().size() == 2, 5000, "two pages");
        tick(2);

        Inventory first = gui.getGui().get(1);
        assertEquals(GUIManager.getFILLER_ITEM(), first.getItem(8), "top row is a frame");
        assertEquals(GUIManager.getFILLER_ITEM(), gui.getGui().get(2).getItem(53), "no next page on the last one");

        click(gui, 1, 53, ClickType.LEFT);
        assertEquals(2, gui.getInGuiPlayers().get(player));
        click(gui, 2, 45, ClickType.LEFT);
        assertEquals(1, gui.getInGuiPlayers().get(player));

        click(gui, 2, 9, ClickType.LEFT);
        GUI last = ArenaGUISetupManager.getGUI(ArenaManager.getInstance().getArena("sg46"), GUIType.Arena_Main);
        assertEquals(last, GUIManager.getInstance().getOpenGUI().get(player), "names sort ignoring case");
        assertEquals(2, gui.getBackToPage().get(player));
    }

    @Test
    void onlyTheBorderMenuOpensOnAnEnabledLadder() {
        NormalLadder ladder = Fixtures.ladder("SGLADDER", LadderType.BASIC, WeightClassType.UNRANKED);
        LadderSetupManager.getInstance().buildLadderSetupGUIs(ladder);
        GUI settings = LadderSetupManager.getGUI(ladder, GUIType.Ladder_Settings);
        GUI border = LadderSetupManager.getGUI(ladder, GUIType.Ladder_ShrinkingBorder);

        int opened = 0;
        boolean editable = ladder.isEditable();
        for (int slot = 10; slot < settings.getGui().get(1).getSize() - 9; slot++) {
            click(settings, 1, slot, ClickType.LEFT);
            if (GUIManager.getInstance().getOpenGUI().get(player) == border) opened++;
        }
        assertEquals(1, opened);
        assertEquals(editable, ladder.isEditable(), "enabled ladder is not edited");
    }

    @Test
    void eventStepsStayWithinTheLimits() {
        EventData data = EventManager.getInstance().getEventData().get(EventType.LMS);
        GUI gui = EventSetupManager.getInstance().getEventSetupGUIs().get(data).get(GUIType.Event_Settings);

        data.setMaxQueueTime(180);
        click(gui, 1, 12, ClickType.LEFT);
        assertEquals(180, data.getMaxQueueTime(), "the limit is 150");
        click(gui, 1, 12, ClickType.RIGHT);
        assertEquals(240, data.getMaxQueueTime());

        data.setMinPlayer(5);
        data.setMaxPlayer(5);
        click(gui, 1, 15, ClickType.RIGHT);
        click(gui, 1, 16, ClickType.LEFT);
        assertEquals(5, data.getMinPlayer());
        assertEquals(5, data.getMaxPlayer());
    }

    @Test
    void removingALadderMovesEveryViewerToTheHub() {
        NormalLadder ladder = Fixtures.ladder("SGVIEWERS", LadderType.BASIC, WeightClassType.UNRANKED);
        LadderSetupManager.getInstance().buildLadderSetupGUIs(ladder);
        GUI settings = LadderSetupManager.getGUI(ladder, GUIType.Ladder_Settings);
        PlayerMock second = join("SetupGui2");
        PlayerMock third = join("SetupGui3");
        for (PlayerMock viewer : new PlayerMock[] {player, second, third}) settings.open(viewer);
        tick(3);

        LadderSetupManager.getInstance().removeLadderGUIs(ladder);
        tick(3);

        GUI hub = GUIManager.getInstance().searchGUI(GUIType.Setup_Hub);
        for (PlayerMock viewer : new PlayerMock[] {player, second, third})
            assertEquals(hub, GUIManager.getInstance().getOpenGUI().get(viewer));
        quit(second);
        quit(third);
    }

    @Test
    void ffaTogglesNeedADisabledArena() {
        FFAArena arena = Fixtures.ffaArena("SGFFA");
        GUI gui = new FFASettingsGui(arena, null);
        boolean before = arena.isReKitAfterKill();

        click(gui, 1, 12, ClickType.LEFT);
        assertEquals(before, arena.isReKitAfterKill());
        assertFalse(messages(player).isEmpty(), "told why");

        arena.setEnabled(false);
        click(gui, 1, 12, ClickType.LEFT);
        assertTrue(before != arena.isReKitAfterKill());
    }
}
