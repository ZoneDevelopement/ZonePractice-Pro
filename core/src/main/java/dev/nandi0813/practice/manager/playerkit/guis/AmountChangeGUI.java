package dev.nandi0813.practice.manager.playerkit.guis;

import dev.nandi0813.practice.manager.gui.GUI;
import dev.nandi0813.practice.manager.gui.GUIType;
import dev.nandi0813.practice.manager.playerkit.StaticItems;
import dev.nandi0813.practice.manager.playerkit.items.KitItem;
import dev.nandi0813.practice.util.InventoryUtil;
import java.util.Map;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

public class AmountChangeGUI extends KitItemEditGUI {

    private final int maxStackSize;

    private static final Map<Integer, Integer> AMOUNTS = Map.of(19, 1, 20, 8, 21, 16, 22, 32, 23, 64);

    public AmountChangeGUI(KitItem kitItem, GUI backTo) {
        super(GUIType.PlayerCustom_ChangeAmount, kitItem, backTo);
        this.maxStackSize = kitItem.getMaterial().getMaxStackSize();
        this.gui.put(1, InventoryUtil.createInventory(StaticItems.CHANGE_AMOUNT_TITLE, 6));
        this.build();
    }

    @Override
    public void build() {
        Inventory inventory = gui.get(1);
        Material material = kitItem.get().getType();

        inventory.setItem(45, StaticItems.CHANGE_AMOUNT_BACK_ICON);
        inventory.setItem(18, StaticItems.CHANGE_CUSTOM_AMOUNT_ICON);

        for (Map.Entry<Integer, Integer> entry : AMOUNTS.entrySet()) {
            if (material.getMaxStackSize() >= entry.getValue()) {
                inventory.setItem(entry.getKey(), new ItemStack(material, entry.getValue()));
            }
        }

        update();
    }

    @Override
    public void update() {
        updatePlayers();
    }

    @Override
    public void handleClickEvent(InventoryClickEvent e) {
        e.setCancelled(true);

        Player player = (Player) e.getWhoClicked();
        int slot = e.getRawSlot();

        switch (slot) {
            case 45:
                backTo.open(player);
                break;
            case 18:
                openNumberInput(player, StaticItems.CHANGE_CUSTOM_AMOUNT_TITLE, maxStackSize, kitItem::setAmount);
                break;
            default:
                if (AMOUNTS.containsKey(slot)) {
                    if (maxStackSize >= AMOUNTS.get(slot)) {
                        kitItem.setAmount(AMOUNTS.get(slot));
                        backTo.update();
                        backTo.open(player);
                    }
                }
                break;
        }
    }
}
