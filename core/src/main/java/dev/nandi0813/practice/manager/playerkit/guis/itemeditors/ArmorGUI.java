package dev.nandi0813.practice.manager.playerkit.guis.itemeditors;

import dev.nandi0813.practice.manager.gui.GUIType;
import dev.nandi0813.practice.manager.playerkit.PlayerKitEditing;
import dev.nandi0813.practice.manager.playerkit.PlayerKitManager;
import dev.nandi0813.practice.manager.playerkit.StaticItems;
import dev.nandi0813.practice.manager.playerkit.items.EditorIcon;
import dev.nandi0813.practice.manager.playerkit.items.KitItem;
import dev.nandi0813.practice.util.InventoryUtil;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;

public class ArmorGUI extends ItemEditor {

    public ArmorGUI(GUIType type, List<EditorIcon> armorIcons) {
        super(
                type,
                new ArrayList<>(Arrays.asList(StaticItems.MAIN_ARMOR_BACK_TO_ICON, StaticItems.MAIN_ARMOR_NONE_ICON)));

        this.gui.put(
                1, InventoryUtil.createInventory(StaticItems.MAIN_ARMOR_GUI_TITLE, StaticItems.MAIN_ARMOR_GUI_SIZE));

        this.icons.addAll(armorIcons);
        this.build();
    }

    @Override
    public void handleClickEvent(InventoryClickEvent e) {
        e.setCancelled(true);

        Player player = (Player) e.getWhoClicked();
        PlayerKitEditing playerKitEditing =
                PlayerKitManager.getInstance().getEditing().get(player);
        if (playerKitEditing == null) return;
        int slot = e.getRawSlot();
        EditorIcon icon = getIcon(slot);

        if (icon == null) {
            return;
        }

        KitItem kitItem = playerKitEditing.getKitItem();
        if (kitItem != null) {
            if (icon.equals(StaticItems.MAIN_ARMOR_NONE_ICON)) {
                kitItem.reset();
            } else if (!icon.equals(StaticItems.MAIN_ARMOR_BACK_TO_ICON)) {
                kitItem.setItemStack(icon.getForPlayerKit());
            }
        }

        playerKitEditing.finishItemSelection(player);
    }

    @Override
    public void handleCloseEvent(InventoryCloseEvent e) {
        Player player = (Player) e.getPlayer();
        PlayerKitEditing playerKitEditing =
                PlayerKitManager.getInstance().getEditing().get(player);
        if (playerKitEditing != null) playerKitEditing.reopenMainEditorLater(player);
    }
}
