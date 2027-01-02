package dev.nandi0813.practice.manager.gui.setup.ladder.laddersettings;

import dev.nandi0813.practice.manager.backend.GUIFile;
import dev.nandi0813.practice.manager.gui.GUI;
import dev.nandi0813.practice.manager.gui.GUIManager;
import dev.nandi0813.practice.manager.gui.GUIType;
import dev.nandi0813.practice.manager.gui.setup.ladder.LadderSetupManager;
import dev.nandi0813.practice.manager.ladder.LadderManager;
import dev.nandi0813.practice.manager.ladder.abstraction.normal.NormalLadder;
import dev.nandi0813.practice.util.Common;
import dev.nandi0813.practice.util.InventoryUtil;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

/** Edits the ender chest of a ladder (slots 0-26). Row 4 holds the back button and filler. */
public class EnderChestSetupGui extends GUI {

    private static final int CHEST_SIZE = 27;
    private static final int BACK_SLOT = 27;

    private final NormalLadder ladder;

    public EnderChestSetupGui(NormalLadder ladder) {
        super(GUIType.Ladder_EnderChest);
        this.gui.put(
                1,
                InventoryUtil.createInventory(
                        GUIFile.getString("GUIS.SETUP.LADDER.ENDER-CHEST.TITLE").replace("%ladder%", ladder.getName()),
                        4));

        this.ladder = ladder;

        build();
    }

    @Override
    public void build() {
        update();
    }

    @Override
    public void update() {
        Inventory inventory = gui.get(1);
        inventory.clear();

        ItemStack[] enderChest = ladder.getKitData().getEnderChest();
        for (int i = 0; i < CHEST_SIZE; i++) inventory.setItem(i, enderChest[i]);

        for (int i = BACK_SLOT + 1; i < 36; i++) inventory.setItem(i, GUIManager.getFILLER_ITEM());
        inventory.setItem(
                BACK_SLOT,
                GUIFile.getGuiItem("GUIS.SETUP.LADDER.INVENTORY.ICONS.BACK-TO").get());

        updatePlayers();
    }

    @Override
    public void handleClickEvent(InventoryClickEvent e) {
        Player player = (Player) e.getWhoClicked();
        int slot = e.getRawSlot();
        int topSize = e.getView().getTopInventory().getSize();

        if (slot >= CHEST_SIZE && slot < topSize) {
            e.setCancelled(true);
            if (slot == BACK_SLOT) {
                save();
                LadderSetupManager.open(ladder, GUIType.Ladder_Inventory, player);
            }
            return;
        }

        if (ladder.isEnabled()) {
            e.setCancelled(true);
            if (slot < CHEST_SIZE) Common.sendLang(player, "COMMAND.SETUP.LADDER.CANT-EDIT-ENABLED");
            return;
        }

        // Only plain picks and places move items, like the storage slots of the inventory setup
        ClickType click = e.getClick();
        if (!(click == ClickType.LEFT || click == ClickType.RIGHT || click == ClickType.NUMBER_KEY))
            e.setCancelled(true);
    }

    @Override
    public void handleDragEvent(InventoryDragEvent e) {
        int topSize = e.getView().getTopInventory().getSize();
        boolean chestOnly = e.getRawSlots().stream().allMatch(slot -> slot < CHEST_SIZE);
        boolean bottomOnly = e.getRawSlots().stream().allMatch(slot -> slot >= topSize);
        if (ladder.isEnabled() || !(chestOnly || bottomOnly)) e.setCancelled(true);
    }

    @Override
    public void handleCloseEvent(InventoryCloseEvent e) {
        save();
    }

    public void save() {
        if (!LadderManager.getInstance().getLadders().contains(ladder) || ladder.isEnabled()) return;

        Inventory inventory = gui.get(1);
        ItemStack[] enderChest = new ItemStack[CHEST_SIZE];
        for (int i = 0; i < CHEST_SIZE; i++) enderChest[i] = inventory.getItem(i);
        ladder.getKitData().setEnderChest(enderChest);
    }
}
