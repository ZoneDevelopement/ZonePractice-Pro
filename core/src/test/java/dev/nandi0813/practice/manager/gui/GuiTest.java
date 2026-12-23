package dev.nandi0813.practice.manager.gui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.nandi0813.practice.manager.backend.ConfigManager;
import dev.nandi0813.practice.manager.duel.DuelManager;
import dev.nandi0813.practice.manager.fight.match.enums.MatchType;
import dev.nandi0813.practice.manager.gui.guis.customladder.premadecustom.CustomLadderSelectorGui;
import dev.nandi0813.practice.manager.gui.guis.queue.QueueSelectorGui;
import dev.nandi0813.practice.manager.gui.guis.selectors.DuelLadderSelectorGui;
import dev.nandi0813.practice.manager.gui.guis.selectors.LadderSelectorGui;
import dev.nandi0813.practice.manager.ladder.abstraction.normal.NormalLadder;
import dev.nandi0813.practice.manager.ladder.enums.LadderType;
import dev.nandi0813.practice.manager.ladder.enums.WeightClassType;
import dev.nandi0813.practice.manager.playerkit.PlayerKitManager;
import dev.nandi0813.practice.manager.profile.ProfileManager;
import dev.nandi0813.practice.manager.queue.Queue;
import dev.nandi0813.practice.manager.queue.QueueManager;
import dev.nandi0813.practice.testkit.Fixtures;
import dev.nandi0813.practice.testkit.PluginTestBase;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import org.bukkit.Material;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryView;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

final class GuiTest extends PluginTestBase {

    static NormalLadder ladder;

    @BeforeAll
    static void setUp() {
        ladder = Fixtures.ladder("SWORD", LadderType.BASIC, WeightClassType.UNRANKED);
        ladder.setIcon(new ItemStack(Material.GOLDEN_SWORD));
        Fixtures.arena("GArena", ladder);
        GUIManager.getInstance().searchGUI(GUIType.Queue_Unranked).update(true);
    }

    private static int counter = 0;

    private static void run(List<String> failures, String label, Runnable action) {
        try {
            action.run();
        } catch (Throwable t) {
            Throwable root = t;
            while (root.getCause() != null) root = root.getCause();
            String at = Arrays.stream(root.getStackTrace())
                    .filter(f -> f.getClassName().startsWith("dev.nandi0813"))
                    .findFirst()
                    .map(StackTraceElement::toString)
                    .orElse("?");
            failures.add(label + " -> " + root + " at " + at);
        }
    }

    @Test
    void everyGuiOpensAndEverySlotClicks() {
        List<String> failures = new ArrayList<>();
        List<Map.Entry<GUIType, GUI>> entries =
                new ArrayList<>(GUIManager.getInstance().getGuis().entrySet());
        entries.sort(Comparator.comparing(entry -> entry.getKey().name()));
        for (Map.Entry<GUIType, GUI> entry : entries) {
            String name = entry.getKey().name();
            GUI gui = entry.getValue();
            PlayerMock player = join("Gui" + counter++);
            player.setOp(true);
            run(failures, name + " open", () -> gui.open(player));
            tick(3);
            if (GUIManager.getInstance().getOpenGUI().get(player) != gui) {
                failures.add(name + " -> did not open");
                quit(player);
                continue;
            }
            int size = player.getOpenInventory().getTopInventory().getSize();
            for (int slot = 0; slot < size; slot++) {
                if (GUIManager.getInstance().getOpenGUI().get(player) != gui) {
                    run(failures, name + " reopen", () -> gui.open(player));
                    tick(3);
                    if (GUIManager.getInstance().getOpenGUI().get(player) != gui) break;
                }
                InventoryView view = player.getOpenInventory();
                ItemStack item = view.getTopInventory().getItem(slot);
                if (item == null || item.getType().isAir()) continue;
                int clicked = slot;
                run(
                        failures,
                        name + " slot " + slot,
                        () -> player.simulateInventoryClick(view, ClickType.LEFT, clicked));
                tick(3);
            }
            player.closeInventory();
            quit(player);
        }
        assertTrue(failures.isEmpty(), String.join("\n", failures));
    }

    @Test
    void unrankedSelectorJoinsTheQueue() {
        PlayerMock player = join("GuiQ1");
        player.performCommand("unranked");
        tick(3);
        assertTrue(GUIManager.getInstance().getOpenGUI().get(player) instanceof QueueSelectorGui, "selector open");
        InventoryView view = player.getOpenInventory();
        int slot = -1;
        for (int i = 0; i < view.getTopInventory().getSize(); i++) {
            ItemStack item = view.getTopInventory().getItem(i);
            if (item != null && item.getType() == Material.GOLDEN_SWORD) {
                slot = i;
                break;
            }
        }
        assertTrue(slot >= 0, "ladder icon shown");
        player.simulateInventoryClick(view, ClickType.LEFT, slot);
        tick(2);
        Queue queue = QueueManager.getInstance().getQueue(player);
        assertNotNull(queue, "queued");
        assertEquals(ladder, queue.getLadder());
        quit(player);
        assertNull(QueueManager.getInstance().getQueue(player), "queue left on quit");
    }

    @Test
    void duelOpensCategorySelectorAndSendsRequest() {
        PlayerMock sender = join("GuiD1");
        PlayerMock target = join("GuiD2");
        sender.addAttachment(plugin, "zpp.duel", true);
        sender.performCommand("duel GuiD2");
        tick(3);
        assertTrue(
                GUIManager.getInstance().getOpenGUI().get(sender) instanceof DuelLadderSelectorGui,
                "duel selector open");
        InventoryView view = sender.getOpenInventory();
        int slot = -1;
        for (int i = 0; i < view.getTopInventory().getSize(); i++) {
            ItemStack item = view.getTopInventory().getItem(i);
            if (item != null && item.getType() == Material.GOLDEN_SWORD) {
                slot = i;
                break;
            }
        }
        assertTrue(slot >= 0, "ladder icon shown");
        sender.simulateInventoryClick(view, ClickType.LEFT, slot);
        tick(2);
        assertTrue(DuelManager.getInstance().isRequested(sender, target), "duel request sent");
        quit(sender);
        quit(target);
    }

    @Test
    void categorySelectorSlotsOverridePerPage() {
        String base = "QUEUE.UNRANKED.SELECTOR-GUI.CATEGORIES.PVP.SELECTOR-SLOTS.";
        GUI gui = GUIManager.getInstance().searchGUI(GUIType.Queue_Unranked);
        PlayerMock player = join("GuiSlots1");
        try {
            ConfigManager.getConfig().set(base + "PVP", -1);
            ConfigManager.getConfig().set(base + "MINIGAMES", 4);
            gui.update(true);

            Inventory page1 = gui.getGui().get(1);
            Inventory page2 = gui.getGui().get(2);
            ItemStack pvpOnOwnPage = page1.getItem(3);
            assertTrue(
                    pvpOnOwnPage == null
                            || (pvpOnOwnPage.getType() != Material.NETHERITE_SWORD
                                    && pvpOnOwnPage.getType() != Material.DIAMOND_SWORD),
                    "PVP hidden on its own page");
            assertEquals(Material.SLIME_BALL, page1.getItem(4).getType(), "MINIGAMES moved to slot 4");
            assertTrue(page1.getItem(5).getType() != Material.SLIME_BALL, "old MINIGAMES slot freed");
            assertEquals(Material.DIAMOND_SWORD, page2.getItem(3).getType(), "PVP selector on MINIGAMES page");
            assertEquals(Material.TNT, page2.getItem(5).getType(), "MINIGAMES selected on its own page");

            gui.open(player, 1);
            tick(3);
            InventoryView view = player.getOpenInventory();
            player.simulateInventoryClick(view, ClickType.LEFT, 4);
            tick(3);
            assertEquals(2, gui.getInGuiPlayers().get(player), "moved selector opens MINIGAMES page");
        } finally {
            ConfigManager.getConfig().set(base + "PVP", null);
            ConfigManager.getConfig().set(base + "MINIGAMES", null);
            ConfigManager.getConfig().set("QUEUE.UNRANKED.SELECTOR-GUI.CATEGORIES.PVP.SELECTOR-SLOTS", null);
            gui.update(true);
            quit(player);
        }
    }

    @Test
    void partyAndKitEditorReuseQueueCategoryLayoutAndMoreItemsCategoryLoads() {
        PlayerMock player = join("GuiLayout1");
        LadderSelectorGui partySplit =
                new LadderSelectorGui(ProfileManager.getInstance().getProfile(player), MatchType.PARTY_SPLIT);
        assertTrue(partySplit instanceof QueueSelectorGui);
        assertEquals(2, partySplit.getGui().size(), "party selector uses configured queue categories");

        GUI kitEditorSelector = GUIManager.getInstance().searchGUI(GUIType.CustomLadder_Selector);
        assertTrue(kitEditorSelector instanceof CustomLadderSelectorGui);
        assertTrue(kitEditorSelector instanceof QueueSelectorGui);
        kitEditorSelector.update(true);
        assertEquals(2, kitEditorSelector.getGui().size(), "kit editor selector uses configured queue categories");

        assertTrue(
                PlayerKitManager.getInstance().getDynamicCategories().stream()
                        .anyMatch(c -> "MORE-ITEMS".equals(c.getId())),
                "playerkit MORE-ITEMS category tab should be loaded");

        quit(player);
    }
}
