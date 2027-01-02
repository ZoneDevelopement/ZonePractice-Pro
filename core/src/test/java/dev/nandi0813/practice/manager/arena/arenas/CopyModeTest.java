package dev.nandi0813.practice.manager.arena.arenas;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.nandi0813.practice.manager.arena.ArenaType;
import dev.nandi0813.practice.manager.arena.arenas.interfaces.NormalArena;
import dev.nandi0813.practice.manager.gui.GUIType;
import dev.nandi0813.practice.manager.gui.setup.arena.ArenaGUISetupManager;
import dev.nandi0813.practice.manager.ladder.abstraction.normal.NormalLadder;
import dev.nandi0813.practice.manager.ladder.enums.LadderType;
import dev.nandi0813.practice.manager.ladder.enums.WeightClassType;
import dev.nandi0813.practice.testkit.Fixtures;
import dev.nandi0813.practice.testkit.PluginTestBase;
import org.bukkit.Material;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

final class CopyModeTest extends PluginTestBase {

    private static NormalLadder buildLadder;
    private static NormalLadder basicLadder;

    @BeforeAll
    static void createLadders() {
        buildLadder = Fixtures.ladder("CMBUILD", LadderType.BUILD, WeightClassType.UNRANKED);
        basicLadder = Fixtures.ladder("CMBASIC", LadderType.BASIC, WeightClassType.UNRANKED);
    }

    private static Arena buildArenaWithBasicLadder(String name) {
        Arena arena = Fixtures.buildArena(name, 2, buildLadder);
        arena.getAssignedLadderTypes().add(LadderType.BASIC);
        arena.getAssignedLadders().add(basicLadder);
        return arena;
    }

    @Test
    void basicLadderUsesOnlyBasicCopies() {
        Arena arena = buildArenaWithBasicLadder("CMARENA");
        assertNull(arena.getAvailableArena(basicLadder), "no basic copy yet");

        ArenaCopy copy = arena.getCopies().get(1);
        copy.setBasic(true);
        assertSame(copy, arena.getAvailableArena(basicLadder), "basic copy picked");

        NormalArena forBuild = arena.getAvailableArena(buildLadder);
        assertNotNull(forBuild);
        assertNotSame(copy, forBuild, "build ladder skips basic copy");
        assertTrue(basicLadder.getAvailableArenas().contains(arena));
    }

    @Test
    void bedAndPortalArenaNeedsBoth() {
        NormalLadder bedWars = Fixtures.ladder("CMBED", LadderType.BEDWARS, WeightClassType.UNRANKED);
        Arena arena = Fixtures.ladderArena("CMBEDPORTAL", bedWars);
        arena.getAssignedLadderTypes().add(LadderType.BRIDGES);
        assertTrue(arena.isReadyToEnable());

        arena.setPortalLoc2(null);
        assertFalse(arena.isReadyToEnable(), "portal missing");
    }

    @Test
    void basicFlagSurvivesReload() {
        Arena arena = Fixtures.buildArena("CMRELOAD", 2, buildLadder);
        arena.getCopies().get(1).setBasic(true);
        arena.setData();

        Arena reloaded = new Arena("CMRELOAD", ArenaType.BUILD);
        ArenaCopy second = reloaded.getCopies().stream()
                .filter(copy -> copy.getNumber() == 2)
                .findFirst()
                .orElseThrow();
        assertTrue(second.isBasic());
        ArenaCopy first = reloaded.getCopies().stream()
                .filter(copy -> copy.getNumber() == 1)
                .findFirst()
                .orElseThrow();
        assertFalse(first.isBasic());
    }

    @Test
    void assignableLaddersOnBuildArenaIncludeBasic() {
        Arena arena = buildArenaWithBasicLadder("CMASSIGN");
        assertTrue(arena.getAssignableLadders().contains(basicLadder));

        Arena basicArena = Fixtures.arena("CMBASICAR", basicLadder);
        assertFalse(basicArena.getAssignableLadders().contains(buildLadder));
    }

    @Test
    void copyGuiRightClickTogglesModeOnlyWhenFree() {
        Arena arena = Fixtures.buildArena("CMGUI", 2, buildLadder);
        ArenaCopy copy2 = arena.getCopies().stream()
                .filter(copy -> copy.getNumber() == 2)
                .findFirst()
                .orElseThrow();
        PlayerMock player = join("CMGUI1");
        player.setOp(true);
        ArenaGUISetupManager.getInstance().buildArenaSetupGUIs(arena);
        tick(3);
        ArenaGUISetupManager.open(arena, GUIType.Arena_Copy, player);
        tick(3);

        copy2.setAvailable(false);
        player.simulateInventoryClick(player.getOpenInventory(), ClickType.RIGHT, copyIconSlot(player, 2));
        tick(3);
        assertFalse(copy2.isBasic(), "in-use copy not switched");

        copy2.setAvailable(true);
        tick(3);
        player.simulateInventoryClick(player.getOpenInventory(), ClickType.RIGHT, copyIconSlot(player, 2));
        tick(3);
        assertTrue(copy2.isBasic(), "free copy switched");

        ArenaCopy copy1 = arena.getCopies().stream()
                .filter(copy -> copy.getNumber() == 1)
                .findFirst()
                .orElseThrow();
        player.simulateInventoryClick(player.getOpenInventory(), ClickType.RIGHT, copyIconSlot(player, 1));
        tick(3);
        assertFalse(copy1.isBasic(), "second basic copy refused");
        assertTrue(arena.getArenaFile().getConfig().getBoolean("copies." + copy2.getName() + ".basic"), "saved");
        quit(player);
    }

    private static int copyIconSlot(PlayerMock player, int amount) {
        Inventory top = player.getOpenInventory().getTopInventory();
        for (int i = 0; i < top.getSize(); i++) {
            ItemStack item = top.getItem(i);
            if (item != null && item.getType() == Material.HOPPER && item.getAmount() == amount) return i;
        }
        throw new AssertionError("copy 2 icon not shown");
    }
}
