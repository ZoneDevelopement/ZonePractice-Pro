package dev.nandi0813.practice.manager.gui.guis.leaderboard;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.nandi0813.practice.manager.gui.GUI;
import dev.nandi0813.practice.manager.gui.GUIManager;
import dev.nandi0813.practice.manager.ladder.abstraction.normal.NormalLadder;
import dev.nandi0813.practice.manager.ladder.enums.LadderType;
import dev.nandi0813.practice.manager.ladder.enums.WeightClassType;
import dev.nandi0813.practice.manager.profile.ProfileManager;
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

final class LadderLeaderboardGuiTest extends PluginTestBase {

    @Test
    void keepsItsContentUntilForced() {
        PlayerMock player = join("LbCache");
        new LbSelectorGui(player, ProfileManager.getInstance().getProfile(player));
        GUI gui = LbSelectorGui.getSharedLbWinGui();
        ItemStack before = gui.getGui().get(1).getItem(0);

        NormalLadder ladder = Fixtures.ladder("LbCache", LadderType.BASIC, WeightClassType.UNRANKED);
        ladder.setIcon(new ItemStack(Material.GOLDEN_HOE));

        assertFalse(gui.update(false));
        assertEquals(before, gui.getGui().get(1).getItem(0));
        assertTrue(gui.update(true));
        assertEquals(Material.GOLDEN_HOE, gui.getGui().get(1).getItem(0).getType());
        quit(player);
    }

    @Test
    void backButtonOpensTheViewersOwnMenu() {
        PlayerMock first = join("LbBackA");
        PlayerMock second = join("LbBackB");
        GUI firstMenu = openWins(first);
        GUI secondMenu = openWins(second);

        clickBack(first);
        clickBack(second);
        assertSame(firstMenu, GUIManager.getInstance().getOpenGUI().get(first));
        assertSame(secondMenu, GUIManager.getInstance().getOpenGUI().get(second));
        quit(first);
        quit(second);
    }

    private static GUI openWins(PlayerMock player) {
        LbSelectorGui menu =
                new LbSelectorGui(player, ProfileManager.getInstance().getProfile(player));
        menu.open(player);
        tick(4);
        click(player, 24);
        assertSame(
                LbSelectorGui.getSharedLbWinGui(),
                GUIManager.getInstance().getOpenGUI().get(player));
        return menu;
    }

    private static void clickBack(PlayerMock player) {
        click(player, 45);
    }

    private static void click(PlayerMock player, int slot) {
        GUIManager.getInstance()
                .onInventoryClick(new InventoryClickEvent(
                        player.getOpenInventory(),
                        InventoryType.SlotType.CONTAINER,
                        slot,
                        ClickType.LEFT,
                        InventoryAction.PICKUP_ALL));
        tick(4);
    }
}
