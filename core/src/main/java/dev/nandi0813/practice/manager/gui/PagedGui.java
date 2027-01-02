package dev.nandi0813.practice.manager.gui;

import dev.nandi0813.practice.ZonePractice;
import dev.nandi0813.practice.manager.backend.GUIFile;
import dev.nandi0813.practice.util.InventoryUtil;
import dev.nandi0813.practice.util.PageUtil;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

/** A list of entries over pages; the bottom row has back or previous page on the left and next page on the right. */
public abstract class PagedGui<T> extends GUI {

    private final int rows;
    private final int spaces;
    private final Map<Integer, Map<Integer, T>> slots = new HashMap<>();

    protected record Pages<T>(Map<Integer, Inventory> gui, Map<Integer, Map<Integer, T>> slots) {}

    protected PagedGui(GUIType type, int rows, int spaces) {
        super(type);
        this.rows = rows;
        this.spaces = spaces;
    }

    protected abstract List<T> getEntries();

    protected abstract String getTitle(int page);

    /** Config path that holds the ICONS section. */
    protected abstract String getConfigPath();

    protected abstract ItemStack getItem(T entry);

    protected abstract void onItemClick(Player player, T entry, int page, InventoryClickEvent e);

    protected void onFirstPageBack(Player player) {}

    /** Clicks on items that are neither an entry nor page navigation. */
    protected void onOtherClick(Player player, int slot, ItemStack item) {}

    /** Adds items around the entries, which then fill the first empty slots. */
    protected void decorate(Inventory inventory) {}

    /** Bottom-left item of the first page. */
    protected ItemStack getFirstPageLeftItem() {
        return GUIFile.getGuiItem(getConfigPath() + ".ICONS.BACK-TO").get();
    }

    /** Arrow to another page; side is LEFT or RIGHT. */
    protected ItemStack getPageItem(String side, int page) {
        return GUIFile.getGuiItem(getConfigPath() + ".ICONS.PAGE-" + side)
                .replace("%page%", String.valueOf(page))
                .get();
    }

    protected ItemStack getFillerItem() {
        return GUIManager.getFILLER_ITEM();
    }

    @Override
    public void build() {
        update();
    }

    @Override
    public void update() {
        Pages<T> pages = buildPages(Integer.MAX_VALUE);
        setSlots(pages);
        replacePages(pages.gui());
    }

    protected Pages<T> buildPages(int maxPages) {
        List<T> entries = getEntries();
        // Made before any page is cleared: viewers may have these inventories open.
        List<ItemStack> items = entries.stream().map(this::getItem).toList();
        Pages<T> pages = new Pages<>(new HashMap<>(), new HashMap<>());

        for (int page = 1;
                page == 1 || (page <= maxPages && PageUtil.isPageValid(entries.size(), page, spaces));
                page++) {
            ItemStack left = page == 1 ? getFirstPageLeftItem() : getPageItem("LEFT", page - 1);
            ItemStack right = PageUtil.isPageValid(entries.size(), page + 1, spaces)
                    ? getPageItem("RIGHT", page + 1)
                    : getFillerItem();

            Inventory inventory = gui.get(page);
            if (inventory == null) inventory = InventoryUtil.createInventory(getTitle(page), rows);
            else inventory.clear();

            int leftSlot = getLeftSlot();
            inventory.setItem(leftSlot, left);
            for (int i = leftSlot + 1; i < leftSlot + 8; i++) inventory.setItem(i, getFillerItem());
            inventory.setItem(leftSlot + 8, right);
            decorate(inventory);

            Map<Integer, T> pageSlots = new HashMap<>();
            for (int i = (page - 1) * spaces; i < Math.min(page * spaces, items.size()); i++) {
                int slot = inventory.firstEmpty();
                // Full when another async build of the same page runs at the same time.
                if (slot == -1) break;
                inventory.setItem(slot, items.get(i));
                pageSlots.put(slot, entries.get(i));
            }

            pages.gui().put(page, inventory);
            pages.slots().put(page, pageSlots);
        }
        return pages;
    }

    protected void setSlots(Pages<T> pages) {
        slots.clear();
        slots.putAll(pages.slots());
    }

    /** Shows the pages at once and removes leftover pages up to lastPage on the next tick. */
    protected void addPages(Pages<T> pages, int lastPage) {
        setSlots(pages);
        gui.putAll(pages.gui());

        for (int page = pages.gui().size() + 1; page <= lastPage; page++) {
            int leftover = page;
            if (gui.containsKey(page))
                Bukkit.getScheduler().runTask(ZonePractice.getInstance(), () -> removePage(leftover));
        }
    }

    protected void removePage(int page) {
        gui.remove(page);
        for (Player player : inGuiPlayers.keySet()) {
            if (inGuiPlayers.get(player) == page) open(player, page - 1);
        }
    }

    private int getLeftSlot() {
        return (rows - 1) * 9;
    }

    @Override
    public void handleClickEvent(InventoryClickEvent e) {
        Player player = (Player) e.getWhoClicked();
        int slot = e.getRawSlot();
        ItemStack item = e.getCurrentItem();

        e.setCancelled(true);

        if (e.getView().getTopInventory().getSize() <= slot) return;
        if (item == null || item.equals(GUIManager.getFILLER_ITEM())) return;

        int page = inGuiPlayers.getOrDefault(player, 1);
        if (slot == getLeftSlot()) {
            if (page == 1) onFirstPageBack(player);
            else open(player, page - 1);
        } else if (slot == getLeftSlot() + 8) {
            if (gui.containsKey(page + 1)) open(player, page + 1);
        } else {
            T entry = slots.getOrDefault(page, Map.of()).get(slot);
            if (entry != null) onItemClick(player, entry, page, e);
            else onOtherClick(player, slot, item);
        }
    }
}
