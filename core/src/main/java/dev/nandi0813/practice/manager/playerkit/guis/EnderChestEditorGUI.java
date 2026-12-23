package dev.nandi0813.practice.manager.playerkit.guis;

import dev.nandi0813.practice.ZonePractice;
import dev.nandi0813.practice.manager.gui.GUI;
import dev.nandi0813.practice.manager.gui.GUIManager;
import dev.nandi0813.practice.manager.gui.GUIType;
import dev.nandi0813.practice.manager.ladder.abstraction.playercustom.CustomLadder;
import dev.nandi0813.practice.manager.playerkit.PlayerKitEditing;
import dev.nandi0813.practice.manager.playerkit.PlayerKitManager;
import dev.nandi0813.practice.manager.playerkit.StaticItems;
import dev.nandi0813.practice.manager.playerkit.items.KitItem;
import dev.nandi0813.practice.util.Common;
import dev.nandi0813.practice.util.InventoryUtil;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

/**
 * Edits the ender chest of a custom kit: the items the player gets in ender chests during its matches.
 * Works like the shulker box editor, but stores the 27 slots directly in the kit data.
 *
 * Layout (5 rows, 45 slots):
 *   Rows 0-2 (slots 0-26): the 27 ender chest slots
 *   Row 3 (slots 27-35):   fillers
 *   Row 4: back (36), clear (40)
 */
public class EnderChestEditorGUI extends GUI {

    private static final int ROWS = 5;
    private static final int SIZE = 27;
    private static final int BACK_SLOT = 36;
    private static final int CLEAR_SLOT = 40;

    private final CustomLadder customLadder;
    /** GUI to return to when done */
    private final GUI returnGui;
    /** The 27 ender chest slots, saved to the kit data on every change */
    private final ItemStack[] contents = new ItemStack[SIZE];

    /** Slot and item being edited through the item category, EnchantGUI or AmountChangeGUI */
    private int activeSlot = -1;

    private KitItem activeKitItem = null;

    public EnderChestEditorGUI(GUI returnGui, CustomLadder customLadder) {
        super(GUIType.PlayerCustom_EnderChestEditor);
        this.returnGui = returnGui;
        this.customLadder = customLadder;

        ItemStack[] saved = customLadder.getKitData().getEnderChest();
        for (int i = 0; i < SIZE; i++) contents[i] = saved[i] != null ? saved[i].clone() : null;

        this.gui.put(1, InventoryUtil.createInventory("<dark_gray>Ender Chest Contents", ROWS));
        build();
    }

    @Override
    public void build() {
        update();
    }

    @Override
    public void update() {
        // Sync the item edited through a category, EnchantGUI or AmountChangeGUI. activeSlot is kept because
        // update() runs once per click while enchanting; it is cleared only in open()
        if (activeSlot >= 0 && activeKitItem != null) {
            ItemStack updated = activeKitItem.get();
            contents[activeSlot] = (updated != null && updated.getType() != Material.AIR) ? updated.clone() : null;
            saveContents();
        }

        Inventory inv = gui.get(1);
        inv.clear();

        for (int i = 0; i < SIZE; i++) {
            ItemStack c = contents[i];
            inv.setItem(i, c == null || c.getType() == Material.AIR ? buildEmptySlot(i) : buildFilledSlot(c));
        }

        for (int i = SIZE; i < 36; i++) inv.setItem(i, GUIManager.getFILLER_ITEM());

        inv.setItem(BACK_SLOT, StaticItems.CATEGORY_GUI_PAGE_BACK_ICON.get());
        inv.setItem(
                CLEAR_SLOT, namedItem(Material.BARRIER, "<red>Clear All Contents", "<gray>Removes all items inside."));

        updatePlayers();
    }

    @Override
    public void handleClickEvent(InventoryClickEvent e) {
        e.setCancelled(true);
        Player player = (Player) e.getWhoClicked();
        int slot = e.getRawSlot();

        if (slot == BACK_SLOT) {
            saveContents();
            returnGui.update();
            returnGui.open(player);
            return;
        }

        if (slot == CLEAR_SLOT) {
            Arrays.fill(contents, null);
            saveContents();
            update(true);
            return;
        }

        if (slot < 0 || slot >= SIZE) return;

        ClickType click = e.getClick();
        ItemStack cur = contents[slot];
        boolean filled = cur != null && cur.getType() != Material.AIR;

        if (click == ClickType.LEFT) {
            PlayerKitEditing editing =
                    PlayerKitManager.getInstance().getEditing().get(player);
            if (editing == null) return;

            // Open the item category to pick what goes in this ender chest slot
            KitItem kitItem = new KitItem(filled ? cur : new ItemStack(Material.LIGHT_BLUE_STAINED_GLASS_PANE), cur);

            activeSlot = slot;
            activeKitItem = kitItem;
            editing.setKitItem(kitItem);
            editing.setEnderChestEditor(this);
            editing.setEnderChestSlot(slot);

            GUIManager.getInstance().searchGUI(GUIType.PlayerCustom_Category).open(player);
        } else if (click == ClickType.SHIFT_LEFT) {
            contents[slot] = null;
            saveContents();
            update(true);
        } else if (filled && click == ClickType.RIGHT) {
            activeSlot = slot;
            activeKitItem = new KitItem(new ItemStack(Material.LIGHT_BLUE_STAINED_GLASS_PANE), cur);
            saveContents();

            if (cur.getType().getMaxStackSize() > 1) new AmountChangeGUI(activeKitItem, this).open(player);
            else if (canBeEnchanted(cur)) new EnchantGUI(activeKitItem, this).open(player);
        } else if (filled && click == ClickType.SHIFT_RIGHT && canBeEnchanted(cur)) {
            activeSlot = slot;
            activeKitItem = new KitItem(new ItemStack(Material.LIGHT_BLUE_STAINED_GLASS_PANE), cur);
            saveContents();
            new EnchantGUI(activeKitItem, this).open(player);
        }
    }

    @Override
    public void open(Player player) {
        // Clear any pending slot edit when the player returns to this GUI
        activeSlot = -1;
        activeKitItem = null;

        PlayerKitEditing editing = PlayerKitManager.getInstance().getEditing().get(player);
        if (editing != null && editing.getEnderChestEditor() == this) editing.clearEnderChestContext();

        super.open(player);
    }

    @Override
    public void handleCloseEvent(InventoryCloseEvent e) {
        saveContents();
        Player player = (Player) e.getPlayer();
        Bukkit.getScheduler()
                .runTaskLater(
                        ZonePractice.getInstance(),
                        () -> {
                            if (!GUIManager.getInstance().getOpenGUI().containsKey(player)) returnGui.open(player);
                        },
                        5L);
    }

    /** Called when the item category returns an item to place into this ender chest slot. */
    public void onItemSelected(int slot, ItemStack item) {
        contents[slot] = (item != null && item.getType() != Material.AIR) ? item.clone() : null;
        saveContents();
    }

    private void saveContents() {
        customLadder.getKitData().setEnderChest(contents);
    }

    private static ItemStack buildFilledSlot(ItemStack item) {
        ItemStack display = item.clone();
        var meta = display.getItemMeta();
        if (meta == null) return display;

        List<Component> lore = meta.lore() != null ? new ArrayList<>(meta.lore()) : new ArrayList<>();
        lore.add(Component.empty());
        lore.add(Common.deserializeMiniMessage("<yellow>Left-click <gray>to replace item"));
        lore.add(Common.deserializeMiniMessage("<yellow>Shift-click <gray>to remove"));

        boolean stackable = item.getType().getMaxStackSize() > 1;
        if (stackable) lore.add(Common.deserializeMiniMessage("<yellow>Right-click <gray>to change amount"));
        if (canBeEnchanted(item)) {
            lore.add(Common.deserializeMiniMessage(
                    stackable ? "<yellow>Shift-right-click <gray>to enchant" : "<yellow>Right-click <gray>to enchant"));
        }

        meta.lore(Common.noItalic(lore));
        display.setItemMeta(meta);
        return display;
    }

    private static ItemStack buildEmptySlot(int index) {
        return namedItem(Material.LIGHT_BLUE_STAINED_GLASS_PANE, "<gray>Slot " + (index + 1));
    }

    private static ItemStack namedItem(Material material, String name, String... lore) {
        ItemStack item = new ItemStack(material);
        var meta = item.getItemMeta();
        if (meta == null) return item;

        meta.displayName(Common.noItalic(Common.deserializeMiniMessage(name)));
        if (lore.length > 0) {
            List<Component> loreLines = new ArrayList<>();
            for (String line : lore) loreLines.add(Common.deserializeMiniMessage(line));
            meta.lore(Common.noItalic(loreLines));
        }
        item.setItemMeta(meta);
        return item;
    }

    private static boolean canBeEnchanted(ItemStack item) {
        if (item == null || item.getType() == Material.AIR) return false;
        for (Enchantment enchantment : Common.getAllEnchantments()) {
            if (enchantment.canEnchantItem(item)) return true;
        }
        return false;
    }
}
