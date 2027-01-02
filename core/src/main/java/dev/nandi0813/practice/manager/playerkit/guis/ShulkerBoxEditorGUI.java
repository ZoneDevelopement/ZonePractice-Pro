package dev.nandi0813.practice.manager.playerkit.guis;

import dev.nandi0813.practice.manager.gui.GUI;
import dev.nandi0813.practice.manager.gui.GUIType;
import dev.nandi0813.practice.manager.playerkit.items.KitItem;
import org.bukkit.Material;
import org.bukkit.block.ShulkerBox;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.BlockStateMeta;

/** Edits the contents of a shulker box already placed in a kit slot. */
public class ShulkerBoxEditorGUI extends ContainerEditorGUI {

    private static final int REMOVE_SLOT = 44;

    /** The kit slot item that contains the shulker box */
    private final KitItem shulkerKitItem;

    public ShulkerBoxEditorGUI(GUI returnGui, KitItem shulkerKitItem) {
        super(
                GUIType.PlayerCustom_ShulkerEditor,
                returnGui,
                "<dark_gray>Shulker Box Contents",
                namedItem(Material.GRAY_STAINED_GLASS_PANE, " "),
                loadContents(shulkerKitItem.get()));
        this.shulkerKitItem = shulkerKitItem;
    }

    private static ItemStack[] loadContents(ItemStack shulkerItem) {
        return shulkerItem.getItemMeta() instanceof BlockStateMeta bsm && bsm.getBlockState() instanceof ShulkerBox box
                ? box.getInventory().getContents()
                : new ItemStack[SIZE];
    }

    @Override
    protected void saveContents() {
        ItemStack shulkerItem = shulkerKitItem.get();
        if (!(shulkerItem.getItemMeta() instanceof BlockStateMeta bsm)) return;
        if (!(bsm.getBlockState() instanceof ShulkerBox box)) return;

        box.getInventory().setContents(contents);
        bsm.setBlockState(box);
        shulkerItem.setItemMeta(bsm);
        shulkerKitItem.setItemStack(shulkerItem);
    }

    @Override
    protected void addButtons(Inventory inventory) {
        inventory.setItem(
                REMOVE_SLOT,
                namedItem(
                        Material.SHULKER_BOX,
                        "<red>Remove Shulker Box",
                        "<gray>Removes this shulker box",
                        "<gray>from the kit slot entirely."));
    }

    @Override
    public void handleClickEvent(InventoryClickEvent e) {
        if (e.getRawSlot() != REMOVE_SLOT) {
            super.handleClickEvent(e);
            return;
        }

        e.setCancelled(true);
        shulkerKitItem.reset();
        returnTo((Player) e.getWhoClicked());
    }
}
