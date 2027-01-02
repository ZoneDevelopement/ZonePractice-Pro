package dev.nandi0813.practice.manager.playerkit.guis;

import dev.nandi0813.practice.ZonePractice;
import dev.nandi0813.practice.manager.gui.GUI;
import dev.nandi0813.practice.manager.gui.GUIManager;
import dev.nandi0813.practice.manager.gui.GUIType;
import dev.nandi0813.practice.manager.playerkit.PlayerKitEditing;
import dev.nandi0813.practice.manager.playerkit.PlayerKitManager;
import dev.nandi0813.practice.manager.playerkit.PlayerKitUtil;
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
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

/**
 * Edits the 27 slots of a container in a custom kit.
 *
 * Layout (5 rows, 45 slots):
 *   Rows 0-2 (slots 0-26): the 27 container slots
 *   Row 3 (slots 27-35):   fillers
 *   Row 4: back (36), clear (40)
 */
public abstract class ContainerEditorGUI extends GUI {

    protected static final int SIZE = 27;
    private static final int ROWS = 5;
    private static final int BACK_SLOT = 36;
    private static final int CLEAR_SLOT = 40;

    /** GUI to return to when done */
    private final GUI returnGui;

    private final ItemStack filler;
    /** The 27 container slots, saved on every change */
    protected final ItemStack[] contents = new ItemStack[SIZE];

    /** Slot and item being edited through the item category, EnchantGUI or AmountChangeGUI */
    private int activeSlot = -1;

    private KitItem activeKitItem = null;

    protected ContainerEditorGUI(GUIType type, GUI returnGui, String title, ItemStack filler, ItemStack[] saved) {
        super(type);
        this.returnGui = returnGui;
        this.filler = filler;
        for (int i = 0; i < SIZE; i++) contents[i] = saved[i] != null ? saved[i].clone() : null;

        this.gui.put(1, InventoryUtil.createInventory(title, ROWS));
        build();
    }

    protected abstract void saveContents();

    /** Called from the constructor, so it must not use the subclass's fields. */
    protected void addButtons(Inventory inventory) {}

    @Override
    public void build() {
        update();
    }

    @Override
    public void update() {
        // activeSlot is kept because update() runs once per click while enchanting; it is cleared only in open()
        if (activeKitItem != null) {
            contents[activeSlot] = activeKitItem.isNull() ? null : activeKitItem.get();
            saveContents();
        }

        Inventory inv = gui.get(1);
        inv.clear();

        for (int i = 0; i < SIZE; i++)
            inv.setItem(i, isEmpty(contents[i]) ? buildEmptySlot(i) : buildFilledSlot(contents[i]));
        for (int i = SIZE; i < 36; i++) inv.setItem(i, filler);

        inv.setItem(BACK_SLOT, StaticItems.CATEGORY_GUI_PAGE_BACK_ICON.get());
        inv.setItem(
                CLEAR_SLOT, namedItem(Material.BARRIER, "<red>Clear All Contents", "<gray>Removes all items inside."));
        addButtons(inv);

        updatePlayers();
    }

    @Override
    public void handleClickEvent(InventoryClickEvent e) {
        e.setCancelled(true);
        Player player = (Player) e.getWhoClicked();
        int slot = e.getRawSlot();

        if (slot == BACK_SLOT) {
            saveContents();
            returnTo(player);
            return;
        }

        if (slot == CLEAR_SLOT) {
            Arrays.fill(contents, null);
            saveContents();
            update();
            return;
        }

        if (slot < 0 || slot >= SIZE) return;

        ClickType click = e.getClick();
        ItemStack cur = contents[slot];
        boolean filled = !isEmpty(cur);

        if (click == ClickType.LEFT) {
            PlayerKitEditing editing =
                    PlayerKitManager.getInstance().getEditing().get(player);
            if (editing == null) return;

            activeSlot = slot;
            activeKitItem = new KitItem(filled ? cur : new ItemStack(Material.LIGHT_BLUE_STAINED_GLASS_PANE), cur);
            editing.setKitItem(activeKitItem);
            editing.setContainerEditor(this);

            GUIManager.getInstance().searchGUI(GUIType.PlayerCustom_Category).open(player);
        } else if (click == ClickType.SHIFT_LEFT) {
            contents[slot] = null;
            saveContents();
            update();
        } else if (filled && click == ClickType.RIGHT) {
            activate(slot);
            if (cur.getType().getMaxStackSize() > 1) new AmountChangeGUI(activeKitItem, this).open(player);
            else if (PlayerKitUtil.canBeEnchanted(cur)) new EnchantGUI(activeKitItem, this).open(player);
        } else if (filled && click == ClickType.SHIFT_RIGHT && PlayerKitUtil.canBeEnchanted(cur)) {
            activate(slot);
            new EnchantGUI(activeKitItem, this).open(player);
        }
    }

    private void activate(int slot) {
        activeSlot = slot;
        activeKitItem = new KitItem(new ItemStack(Material.LIGHT_BLUE_STAINED_GLASS_PANE), contents[slot]);
        saveContents();
    }

    protected void returnTo(Player player) {
        returnGui.update();
        returnGui.open(player);
    }

    @Override
    public void open(Player player) {
        // Clear any pending slot edit when the player returns to this GUI
        activeSlot = -1;
        activeKitItem = null;

        PlayerKitEditing editing = PlayerKitManager.getInstance().getEditing().get(player);
        if (editing != null) editing.clearContainerEditor(this);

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

    private static boolean isEmpty(ItemStack item) {
        return item == null || item.getType() == Material.AIR;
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
        if (PlayerKitUtil.canBeEnchanted(item)) {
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

    protected static ItemStack namedItem(Material material, String name, String... lore) {
        ItemStack item = new ItemStack(material);
        var meta = item.getItemMeta();
        if (meta == null) return item;

        meta.displayName(Common.noItalic(Common.deserializeMiniMessage(name)));
        if (lore.length > 0)
            meta.lore(Common.noItalic(
                    Arrays.stream(lore).map(Common::deserializeMiniMessage).toList()));
        item.setItemMeta(meta);
        return item;
    }
}
