package dev.nandi0813.practice.manager.ladder;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.nandi0813.practice.manager.fight.match.util.KitUtil;
import dev.nandi0813.practice.manager.gui.GUIType;
import dev.nandi0813.practice.manager.gui.setup.ladder.LadderSetupManager;
import dev.nandi0813.practice.manager.ladder.abstraction.normal.NormalLadder;
import dev.nandi0813.practice.manager.ladder.enums.LadderType;
import dev.nandi0813.practice.manager.ladder.enums.WeightClassType;
import dev.nandi0813.practice.manager.ladder.util.LadderUtil;
import dev.nandi0813.practice.testkit.Fixtures;
import dev.nandi0813.practice.testkit.PluginTestBase;
import java.util.Arrays;
import org.bukkit.Material;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

// Custom ladder kit persistence: the setup GUI, shutdown/startup save and load, and the admin inventory command.
final class LadderKitPersistenceTest extends PluginTestBase {

    @Test
    void guiKitSurvivesCloseEnableAndMatchLoad() {
        NormalLadder ladder = kitLadder("KITP1");
        PlayerMock op = join("KitP1Op");
        op.setOp(true);
        placeKitInSetupGui(ladder, op);

        assertTrue(
                has(ladder.getKitData().getStorage(), Material.DIAMOND_SWORD),
                "step 1: DIAMOND_SWORD missing from ladder storage after closing the Ladder_Inventory GUI");
        assertTrue(
                bootsIn(ladder.getKitData().getArmor()),
                "step 1: IRON_BOOTS missing from ladder armor[0] after closing the Ladder_Inventory GUI");

        LadderUtil.enableLadder(ladder);

        PlayerMock secondPlayer = join("KitP1Second");
        KitUtil.loadDefaultLadderKit(secondPlayer, null, ladder);
        tick(2);
        assertTrue(
                secondPlayer.getInventory().contains(Material.DIAMOND_SWORD),
                "step 1: DIAMOND_SWORD missing from the player inventory after KitUtil.loadDefaultLadderKit");
        assertTrue(
                secondPlayer.getInventory().getBoots() != null
                        && secondPlayer.getInventory().getBoots().getType() == Material.IRON_BOOTS,
                "step 1: IRON_BOOTS missing from the player armor after KitUtil.loadDefaultLadderKit");

        quit(op);
        quit(secondPlayer);
    }

    @Test
    void kitSurvivesSaveAndReload() throws Exception {
        NormalLadder ladder = kitLadder("KITP2");
        PlayerMock op = join("KitP2Op");
        op.setOp(true);
        placeKitInSetupGui(ladder, op);
        LadderUtil.enableLadder(ladder);

        NormalLadder reloaded = saveAndReload(ladder);

        assertTrue(
                has(reloaded.getKitData().getStorage(), Material.DIAMOND_SWORD),
                "step 2: DIAMOND_SWORD missing from the reloaded ladder storage after LadderManager.saveLadders");
        assertTrue(
                bootsIn(reloaded.getKitData().getArmor()),
                "step 2: IRON_BOOTS missing from the reloaded ladder armor[0] after LadderManager.saveLadders");
        assertTrue(reloaded.isEnabled(), "step 2: reloaded ladder is not enabled after LadderManager.saveLadders");

        quit(op);
    }

    @Test
    void reopenAfterReloadKeepsKit() throws Exception {
        NormalLadder ladder = kitLadder("KITP3");
        PlayerMock op = join("KitP3Op");
        op.setOp(true);
        placeKitInSetupGui(ladder, op);
        LadderUtil.enableLadder(ladder);

        NormalLadder reloaded = saveAndReload(ladder);
        reloaded.setEnabled(false);

        assertNotNull(
                LadderSetupManager.getGUI(reloaded, GUIType.Ladder_Inventory),
                "step 3: Ladder_Inventory GUI not built for the reloaded ladder");
        LadderSetupManager.open(reloaded, GUIType.Ladder_Inventory, op);
        tick(3);
        op.closeInventory();
        tick(2);

        assertTrue(
                has(reloaded.getKitData().getStorage(), Material.DIAMOND_SWORD),
                "step 3: DIAMOND_SWORD lost from the reloaded ladder after reopening and closing the Ladder_Inventory GUI");
        assertTrue(
                bootsIn(reloaded.getKitData().getArmor()),
                "step 3: IRON_BOOTS lost from the reloaded ladder armor after reopening and closing the Ladder_Inventory GUI");

        quit(op);
    }

    @Test
    void ladderInventoryCommandThenGuiCloseKeepsKit() {
        NormalLadder ladder = kitLadder("KITP4");
        PlayerMock op = join("KitP4Op");
        op.setOp(true);
        op.getInventory().setItem(0, new ItemStack(Material.DIAMOND_SWORD));
        op.getInventory().setItem(1, new ItemStack(Material.GOLDEN_APPLE, 8));
        op.getInventory().setBoots(new ItemStack(Material.IRON_BOOTS));

        op.performCommand("ladder set inventory KITP4");
        tick(3);
        assertTrue(
                has(ladder.getKitData().getStorage(), Material.DIAMOND_SWORD),
                "step 4: DIAMOND_SWORD missing from ladder storage after the 'ladder set inventory' command");

        LadderSetupManager.open(ladder, GUIType.Ladder_Inventory, op);
        tick(3);
        op.closeInventory();
        tick(2);

        assertTrue(
                has(ladder.getKitData().getStorage(), Material.DIAMOND_SWORD),
                "step 4: DIAMOND_SWORD lost after opening and closing the Ladder_Inventory GUI following the command");
        assertTrue(
                bootsIn(ladder.getKitData().getArmor()),
                "step 4: IRON_BOOTS lost from ladder armor after opening and closing the Ladder_Inventory GUI following the command");

        quit(op);
    }

    // A disabled fixture ladder with an empty kit and its setup GUIs built, as the startup and create paths do.
    private static NormalLadder kitLadder(String name) {
        NormalLadder ladder = Fixtures.ladder(name, LadderType.BASIC, WeightClassType.UNRANKED);
        ladder.setEnabled(false);
        ladder.getKitData().setStorage(new ItemStack[36]);
        ladder.getKitData().setArmor(new ItemStack[4]);
        LadderSetupManager.getInstance().buildLadderSetupGUIs(ladder);
        return ladder;
    }

    // Writes the items the way InventoryGui.save() reads them: slot 27 is hotbar 0, slot 50 is boots.
    private static void placeKitInSetupGui(NormalLadder ladder, PlayerMock op) {
        LadderSetupManager.open(ladder, GUIType.Ladder_Inventory, op);
        tick(3);
        assertNotNull(
                LadderSetupManager.getGUI(ladder, GUIType.Ladder_Inventory),
                "setup: Ladder_Inventory GUI not built for " + ladder.getName());
        Inventory top = op.getOpenInventory().getTopInventory();
        top.setItem(27, new ItemStack(Material.DIAMOND_SWORD));
        top.setItem(28, new ItemStack(Material.GOLDEN_APPLE, 8));
        top.setItem(50, new ItemStack(Material.IRON_BOOTS));
        op.closeInventory();
        tick(2);
    }

    // Same steps as shutdown (LadderManager.saveLadders) and startup (LadderManager.loadLadders, then loadGUIs).
    private static NormalLadder saveAndReload(NormalLadder ladder) throws ReflectiveOperationException {
        LadderManager.getInstance().saveLadders();
        LadderManager.getInstance().getLadders().remove(ladder);

        NormalLadder reloaded = (NormalLadder) ladder.getType()
                .getClassInstance()
                .getConstructor(String.class, LadderType.class)
                .newInstance(ladder.getName(), ladder.getType());
        LadderManager.getInstance().getLadders().add(reloaded);
        LadderSetupManager.getInstance().buildLadderSetupGUIs(reloaded);
        return reloaded;
    }

    private static boolean has(ItemStack[] items, Material material) {
        return items != null && Arrays.stream(items).anyMatch(item -> item != null && item.getType() == material);
    }

    private static boolean bootsIn(ItemStack[] armor) {
        return armor != null && armor.length > 0 && armor[0] != null && armor[0].getType() == Material.IRON_BOOTS;
    }
}
