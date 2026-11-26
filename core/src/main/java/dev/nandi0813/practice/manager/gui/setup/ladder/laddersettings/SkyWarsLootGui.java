package dev.nandi0813.practice.manager.gui.setup.ladder.laddersettings;

import dev.nandi0813.practice.manager.backend.GUIFile;
import dev.nandi0813.practice.manager.gui.GUI;
import dev.nandi0813.practice.manager.gui.GUIManager;
import dev.nandi0813.practice.manager.gui.GUIType;
import dev.nandi0813.practice.manager.gui.setup.ladder.LadderSetupManager;
import dev.nandi0813.practice.manager.ladder.LadderManager;
import dev.nandi0813.practice.manager.ladder.type.SkyWars;
import dev.nandi0813.practice.util.Common;
import dev.nandi0813.practice.util.InventoryUtil;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

@Getter
public class SkyWarsLootGui extends GUI {

    private static final int PAGES = 5;
    private static final int LOOT_SLOTS = 45;

    private final SkyWars ladder;

    public SkyWarsLootGui(SkyWars ladder) {
        super(GUIType.Ladder_SkyWarsLoot);
        for (int page = 1; page <= PAGES; page++) {
            this.gui.put(
                    page,
                    InventoryUtil.createInventory(
                            GUIFile.getString("GUIS.SETUP.LADDER.SKYWARS-LOOT.TITLE")
                                    .replace("%ladder%", ladder.getName())
                                    .replace("%page%", String.valueOf(page)),
                            6));
        }
        this.ladder = ladder;

        build();
    }

    @Override
    public void build() {
        for (Inventory inventory : gui.values()) {
            // Set filler items
            for (int i = 46; i <= 53; i++) inventory.setItem(i, GUIManager.getFILLER_ITEM());

            // Navigation item
            inventory.setItem(
                    45,
                    GUIFile.getGuiItem("GUIS.SETUP.LADDER.SKYWARS-LOOT.ICONS.GO-BACK")
                            .get());
        }

        for (int page = 1; page <= PAGES; page++) {
            Inventory inventory = gui.get(page);

            if (page > 1)
                inventory.setItem(
                        48,
                        GUIFile.getGuiItem("GUIS.SETUP.LADDER.SKYWARS-LOOT.ICONS.PAGE-LEFT")
                                .replace("%page%", String.valueOf(page - 1))
                                .get());
            if (page < PAGES)
                inventory.setItem(
                        50,
                        GUIFile.getGuiItem("GUIS.SETUP.LADDER.SKYWARS-LOOT.ICONS.PAGE-RIGHT")
                                .replace("%page%", String.valueOf(page + 1))
                                .get());
        }

        update();
    }

    @Override
    public void update() {
        if (ladder.getSkyWarsLoot() != null) {
            ItemStack[] loot = ladder.getSkyWarsLoot();
            for (int page = 1; page <= PAGES; page++) {
                for (int slot = 0; slot < LOOT_SLOTS; slot++) {
                    int index = (page - 1) * LOOT_SLOTS + slot;
                    gui.get(page).setItem(slot, index < loot.length ? loot[index] : null);
                }
            }
        }

        updatePlayers();
    }

    @Override
    public void handleClickEvent(InventoryClickEvent e) {
        Player player = (Player) e.getWhoClicked();
        Inventory inventory = e.getView().getTopInventory();
        int page = inGuiPlayers.getOrDefault(player, 1);

        int slot = e.getRawSlot();

        if (LOOT_SLOTS <= slot && slot < inventory.getSize()) {
            e.setCancelled(true);

            if (slot == 45) LadderSetupManager.open(ladder, GUIType.Ladder_Settings, player);
            else if (slot == 48 && page > 1) {
                if (!ladder.isEnabled()) save();
                open(player, page - 1);
            } else if (slot == 50 && page < PAGES) {
                if (!ladder.isEnabled()) save();
                open(player, page + 1);
            }
            return;
        }

        if (inventory.getSize() > slot) {
            if (ladder.isEnabled()) {
                e.setCancelled(true);
                Common.sendLang(player, "COMMAND.SETUP.LADDER.CANT-EDIT-ENABLED");
            }
        }
    }

    @Override
    public void handleDragEvent(InventoryDragEvent e) {
        if (ladder.isEnabled()) {
            e.setCancelled(true);
            return;
        }

        for (int slot : e.getRawSlots()) {
            if (LOOT_SLOTS <= slot && slot <= 53) {
                e.setCancelled(true);
                return;
            }
        }
    }

    public void handleCloseEvent(InventoryCloseEvent e) {
        if (LadderManager.getInstance().getLadders().contains(ladder) && !ladder.isEnabled()) this.save();
    }

    public void save() {
        List<ItemStack> content = new ArrayList<>();

        for (int page = 1; page <= PAGES; page++)
            for (int slot = 0; slot < LOOT_SLOTS; slot++)
                content.add(gui.get(page).getItem(slot));

        int size = content.size();
        while (size > LOOT_SLOTS && content.get(size - 1) == null) size--;

        ladder.setSkyWarsLoot(content.subList(0, size).toArray(new ItemStack[0]));
    }
}
