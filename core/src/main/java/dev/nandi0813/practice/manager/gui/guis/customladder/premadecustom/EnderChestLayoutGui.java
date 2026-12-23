package dev.nandi0813.practice.manager.gui.guis.customladder.premadecustom;

import dev.nandi0813.practice.ZonePractice;
import dev.nandi0813.practice.manager.backend.LanguageManager;
import dev.nandi0813.practice.manager.fight.match.util.CustomKit;
import dev.nandi0813.practice.manager.gui.GUI;
import dev.nandi0813.practice.manager.gui.GUIType;
import dev.nandi0813.practice.manager.ladder.abstraction.normal.NormalLadder;
import dev.nandi0813.practice.util.InventoryUtil;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

/** Lets the player arrange their ender chest layout for a custom ladder kit. Items only move between its own slots. */
public class EnderChestLayoutGui extends GUI {

    private final GUI backTo;
    private final CustomKit customKit;
    private final NormalLadder ladder;

    public EnderChestLayoutGui(GUI backTo, CustomKit customKit, NormalLadder ladder) {
        super(GUIType.CustomLadder_EnderChestLayout);

        this.backTo = backTo;
        this.customKit = customKit;
        this.ladder = ladder;
        this.gui.put(1, InventoryUtil.createInventory(LanguageManager.getString("MATCH.ENDER-CHEST-TITLE"), 3));

        build();
    }

    @Override
    public void build() {
        update();
    }

    @Override
    public void update() {
        ItemStack[] ladderDefault = ladder.getKitData().getEnderChest();
        ItemStack[] layout = CustomKit.sameItems(customKit.getEnderChest(), ladderDefault)
                ? customKit.getEnderChest()
                : ladderDefault;
        Inventory inventory = gui.get(1);
        inventory.setContents(layout.clone());
    }

    @Override
    public void handleClickEvent(InventoryClickEvent e) {
        int topSize = e.getView().getTopInventory().getSize();
        boolean ownSlot = e.getRawSlot() >= 0 && e.getRawSlot() < topSize;
        boolean plainClick = e.getClick() == ClickType.LEFT || e.getClick() == ClickType.RIGHT;

        // Only plain left/right picks and places inside this GUI; shift, number keys, drops, double-click and the
        // player inventory are cancelled
        if (!ownSlot || !plainClick) e.setCancelled(true);
    }

    @Override
    public void handleDragEvent(InventoryDragEvent e) {
        int topSize = e.getView().getTopInventory().getSize();
        for (int slot : e.getRawSlots()) {
            if (slot >= topSize) {
                e.setCancelled(true);
                return;
            }
        }
    }

    @Override
    public void handleCloseEvent(InventoryCloseEvent e) {
        Player player = (Player) e.getPlayer();

        // A layout that no longer matches the ladder's items is discarded, the previous one is kept
        ItemStack[] layout = gui.get(1).getContents();
        if (CustomKit.sameItems(layout, ladder.getKitData().getEnderChest())) customKit.setEnderChest(layout);

        // Back to the editor one tick later, after this close event has finished
        Bukkit.getScheduler()
                .runTaskLater(
                        ZonePractice.getInstance(),
                        () -> {
                            if (!player.isOnline()) return;
                            backTo.update();
                            backTo.open(player);
                        },
                        1L);
    }
}
