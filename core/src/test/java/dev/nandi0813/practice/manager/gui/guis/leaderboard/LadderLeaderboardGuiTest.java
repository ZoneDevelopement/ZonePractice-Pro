package dev.nandi0813.practice.manager.gui.guis.leaderboard;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.nandi0813.practice.manager.gui.GUI;
import dev.nandi0813.practice.manager.ladder.abstraction.normal.NormalLadder;
import dev.nandi0813.practice.manager.ladder.enums.LadderType;
import dev.nandi0813.practice.manager.ladder.enums.WeightClassType;
import dev.nandi0813.practice.manager.profile.ProfileManager;
import dev.nandi0813.practice.testkit.Fixtures;
import dev.nandi0813.practice.testkit.PluginTestBase;
import org.bukkit.Material;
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
}
