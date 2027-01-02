package dev.nandi0813.practice.manager.playerkit.guis;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.nandi0813.practice.manager.gui.GUI;
import dev.nandi0813.practice.manager.gui.GUIManager;
import dev.nandi0813.practice.manager.gui.GUIType;
import dev.nandi0813.practice.manager.ladder.abstraction.playercustom.CustomLadder;
import dev.nandi0813.practice.manager.playerkit.PlayerKitEditing;
import dev.nandi0813.practice.manager.playerkit.StaticItems;
import dev.nandi0813.practice.manager.playerkit.items.KitItem;
import dev.nandi0813.practice.manager.profile.ProfileManager;
import dev.nandi0813.practice.testkit.PluginTestBase;
import org.bukkit.Material;
import org.bukkit.block.ShulkerBox;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryAction;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.BlockStateMeta;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

final class ContainerEditorGuiTest extends PluginTestBase {

    private static final int SWORD_SLOT = 2;

    private PlayerMock player;
    private CustomLadder kit;

    @BeforeEach
    void setUp() {
        player = join("ContainerEditor");
        kit = new CustomLadder(ProfileManager.getInstance().getProfile(player), "player-custom-kit.0", 1);
        kit.getMainGUI().open(player);
        tick(8);
    }

    @AfterEach
    void tearDown() {
        quit(player);
    }

    private GUI openGui() {
        return GUIManager.getInstance().getOpenGUI().get(player);
    }

    private ItemStack shown(int slot) {
        return player.getOpenInventory().getTopInventory().getItem(slot);
    }

    private void open(GUI gui) {
        gui.open(player);
        tick(8);
    }

    private void click(int slot) {
        GUIManager.getInstance()
                .onInventoryClick(new InventoryClickEvent(
                        player.getOpenInventory(),
                        InventoryType.SlotType.CONTAINER,
                        slot,
                        ClickType.LEFT,
                        InventoryAction.PICKUP_ALL));
        tick(8);
    }

    private void pickWeapon() {
        click(StaticItems.CATEGORY_GUI_WEAPON_TOOLS_ICON.getSlot());
        assertEquals(GUIType.PlayerCustom_Weapons_Tools, openGui().getType());
        click(SWORD_SLOT);
    }

    private static ItemStack[] contents(KitItem shulker) {
        BlockStateMeta meta = (BlockStateMeta) shulker.get().getItemMeta();
        return ((ShulkerBox) meta.getBlockState()).getInventory().getContents();
    }

    @Test
    void pickedItemIsStoredInTheEnderChest() {
        GUI editor = new EnderChestEditorGUI(kit.getMainGUI(), kit);
        open(editor);
        click(5);
        int shulkers = StaticItems.CATEGORY_GUI_SHULKER_ICON.getSlot();
        assertEquals(
                StaticItems.CATEGORY_GUI_SHULKER_ICON.getMaterial(),
                shown(shulkers).getType());

        pickWeapon();

        assertSame(editor, openGui());
        ItemStack stored = kit.getKitData().getEnderChest()[5];
        assertTrue(stored.getType().name().endsWith("_SWORD"));
        assertEquals(stored.getType(), shown(5).getType());
    }

    @Test
    void pickedItemIsStoredInTheShulkerBoxWithoutNestedShulkers() {
        KitItem shulker = new KitItem(new ItemStack(Material.STONE), new ItemStack(Material.RED_SHULKER_BOX));
        GUI editor = new ShulkerBoxEditorGUI(kit.getMainGUI(), shulker);
        open(editor);
        click(5);
        int shulkers = StaticItems.CATEGORY_GUI_SHULKER_ICON.getSlot();
        assertNull(shown(shulkers), "shulker category is hidden");
        click(shulkers);
        assertEquals(GUIType.PlayerCustom_Category, openGui().getType());

        pickWeapon();

        assertSame(editor, openGui());
        assertTrue(contents(shulker)[5].getType().name().endsWith("_SWORD"));
        assertNull(kit.getKitData().getEnderChest()[5]);
    }

    @Test
    void itemPickedForAShulkerBoxInsideTheEnderChestReturnsToTheShulkerBox() {
        EnderChestEditorGUI enderChest = new EnderChestEditorGUI(kit.getMainGUI(), kit);
        ShulkerBoxEditorGUI shulker = new ShulkerBoxEditorGUI(
                enderChest, new KitItem(new ItemStack(Material.STONE), new ItemStack(Material.RED_SHULKER_BOX)));
        PlayerKitEditing editing = new PlayerKitEditing(kit);
        editing.setContainerEditor(enderChest);
        editing.setContainerEditor(shulker);
        editing.finishItemSelection(player);
        tick(8);
        assertSame(shulker, openGui());
    }

    @Test
    void removeButtonEmptiesTheKitSlotOnlyForShulkers() {
        KitItem shulker = new KitItem(new ItemStack(Material.STONE), new ItemStack(Material.RED_SHULKER_BOX));
        open(new ShulkerBoxEditorGUI(kit.getMainGUI(), shulker));
        click(44);
        assertTrue(shulker.isNull());
        assertSame(kit.getMainGUI(), openGui());

        GUI enderChest = new EnderChestEditorGUI(kit.getMainGUI(), kit);
        open(enderChest);
        assertNull(shown(44));
        click(44);
        assertSame(enderChest, openGui());
    }
}
