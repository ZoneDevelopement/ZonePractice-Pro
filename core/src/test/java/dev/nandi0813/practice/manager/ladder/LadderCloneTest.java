package dev.nandi0813.practice.manager.ladder;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.nandi0813.practice.manager.arena.arenas.Arena;
import dev.nandi0813.practice.manager.ladder.abstraction.normal.NormalLadder;
import dev.nandi0813.practice.manager.ladder.enums.LadderType;
import dev.nandi0813.practice.manager.ladder.enums.WeightClassType;
import dev.nandi0813.practice.testkit.Fixtures;
import dev.nandi0813.practice.testkit.PluginTestBase;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

final class LadderCloneTest extends PluginTestBase {

    @Test
    void cloneCopiesSettingsAndStartsDisabled() throws Exception {
        NormalLadder src = Fixtures.ladder("ClnSrc", LadderType.BASIC, WeightClassType.UNRANKED);
        src.setHearts(7);
        Arena arena = Fixtures.arena("ClnArena", src);

        NormalLadder clone = LadderManager.getInstance().cloneLadder(src, "ClnCopy");

        assertSame(clone, LadderManager.getInstance().getLadder("ClnCopy"));
        assertEquals(LadderType.BASIC, clone.getType());
        assertFalse(clone.isEnabled());
        assertEquals(7, clone.getHearts());
        assertEquals(Material.DIAMOND_SWORD, clone.getKitData().getStorage()[0].getType());
        assertEquals(Material.DIAMOND_SWORD, clone.getIcon().getType());
        assertTrue(clone.getPreviouslyAssignedArenas().contains(arena.getName()));
        assertFalse(arena.getAssignedLadders().contains(clone));
        assertTrue(src.isEnabled());
        assertEquals("ClnSrc", src.getName());
    }

    @Test
    void cloneCopiesEnderChest() throws Exception {
        NormalLadder src = Fixtures.ladder("ClnEcSrc", LadderType.BASIC, WeightClassType.UNRANKED);
        ItemStack[] enderChest = new ItemStack[27];
        enderChest[0] = new ItemStack(Material.ENDER_PEARL, 4);
        src.getKitData().setEnderChest(enderChest);

        NormalLadder clone = LadderManager.getInstance().cloneLadder(src, "ClnEcCopy");

        assertEquals(Material.ENDER_PEARL, clone.getKitData().getEnderChest()[0].getType());
    }

    @Test
    void commandRejectsTakenName() {
        Fixtures.ladder("ClnSrc2", LadderType.BASIC, WeightClassType.UNRANKED);
        PlayerMock op = join("ClnOp");
        op.setOp(true);

        int before = LadderManager.getInstance().getLadders().size();
        op.performCommand("ladder clone ClnSrc2 ClnSrc2");
        tick(2);
        assertEquals(before, LadderManager.getInstance().getLadders().size());

        op.performCommand("ladder clone ClnSrc2 ClnCmd");
        tick(5);
        assertNotNull(LadderManager.getInstance().getLadder("ClnCmd"));
        quit(op);
    }
}
