package dev.nandi0813.practice.manager.gui;

import dev.nandi0813.practice.manager.backend.GUIFile;
import dev.nandi0813.practice.manager.ladder.LadderManager;
import dev.nandi0813.practice.manager.ladder.abstraction.normal.NormalLadder;
import dev.nandi0813.practice.util.InventoryUtil;
import dev.nandi0813.practice.util.PageUtil;
import java.util.*;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

public abstract class PagedLadderGui extends GUI {

    private static final int SPACES = 45;

    private final Map<Integer, Map<Integer, String>> ladderSlots = new HashMap<>();

    protected PagedLadderGui(GUIType type) {
        super(type);
    }

    protected abstract Collection<NormalLadder> getListedLadders();

    protected abstract String getTitle(int page);

    /** Config path that holds ICONS.PAGE-LEFT and ICONS.PAGE-RIGHT. */
    protected abstract String getConfigPath();

    protected abstract ItemStack getLadderItem(NormalLadder ladder);

    /** Item in the bottom-left slot of the first page, a back button or a filler. */
    protected abstract ItemStack getFirstPageLeftItem();

    protected abstract void onLadderClick(Player player, NormalLadder ladder, int page);

    /** Click-aware variant; by default it calls {@link #onLadderClick(Player, NormalLadder, int)}. */
    protected void onLadderClick(Player player, NormalLadder ladder, int page, InventoryClickEvent e) {
        onLadderClick(player, ladder, page);
    }

    protected void onFirstPageBack(Player player) {}

    /** Clicks from players this returns false for are ignored and not cancelled. */
    protected boolean acceptsClicks(Player player) {
        return true;
    }

    protected boolean shouldUpdate() {
        return true;
    }

    @Override
    public void build() {
        update();
    }

    @Override
    public void update() {
        if (!shouldUpdate()) return;

        List<NormalLadder> ladders = new ArrayList<>(getListedLadders());
        ladders.sort(Comparator.comparing(NormalLadder::getName, String::compareToIgnoreCase));

        Map<Integer, Inventory> existingInventories = new HashMap<>(gui);
        Map<Integer, Inventory> newGui = new HashMap<>();
        Map<Integer, Map<Integer, String>> newLadderSlots = new HashMap<>();

        for (int page = 1; PageUtil.isPageValid(ladders.size(), page, SPACES) || page == 1; page++) {
            Inventory inventory = existingInventories.get(page);
            String title = getTitle(page);
            if (inventory == null || inventory.getSize() != 6 * 9) {
                inventory = InventoryUtil.createInventory(title, 6);
            } else {
                inventory.clear();
            }
            newGui.put(page, inventory);

            for (int i = 45; i < 54; i++) inventory.setItem(i, GUIManager.getFILLER_ITEM());

            Map<Integer, String> pageSlots = new HashMap<>();
            int startIndex = (page - 1) * SPACES;
            int endIndex = Math.min(startIndex + SPACES, ladders.size());
            for (int i = startIndex; i < endIndex; i++) {
                int slot = inventory.firstEmpty();
                if (slot == -1 || slot >= 45) break;

                NormalLadder ladder = ladders.get(i);
                inventory.setItem(slot, getLadderItem(ladder));
                pageSlots.put(slot, ladder.getName());
            }
            newLadderSlots.put(page, pageSlots);

            ItemStack left = page == 1
                    ? getFirstPageLeftItem()
                    : GUIFile.getGuiItem(getConfigPath() + ".ICONS.PAGE-LEFT")
                            .replace("%page%", String.valueOf(page - 1))
                            .get();
            inventory.setItem(45, left);

            ItemStack right = PageUtil.isPageValid(ladders.size(), page + 1, SPACES)
                    ? GUIFile.getGuiItem(getConfigPath() + ".ICONS.PAGE-RIGHT")
                            .replace("%page%", String.valueOf(page + 1))
                            .get()
                    : GUIManager.getFILLER_ITEM();
            inventory.setItem(53, right);
        }

        ladderSlots.clear();
        ladderSlots.putAll(newLadderSlots);

        replacePages(newGui);
    }

    @Override
    public void handleClickEvent(InventoryClickEvent e) {
        Player player = (Player) e.getWhoClicked();
        if (!acceptsClicks(player)) return;

        Inventory inventory = e.getView().getTopInventory();

        int slot = e.getRawSlot();
        ItemStack currentItem = e.getCurrentItem();

        e.setCancelled(true);

        if (inventory.getSize() <= slot) return;
        if (currentItem == null) return;
        if (currentItem.equals(GUIManager.getFILLER_ITEM())) return;

        int page = inGuiPlayers.getOrDefault(player, 1);
        if (slot == 45) {
            if (page == 1) {
                onFirstPageBack(player);
            } else if (gui.containsKey(page - 1)) {
                open(player, page - 1);
            }
        } else if (slot == 53) {
            if (gui.containsKey(page + 1)) {
                open(player, page + 1);
            }
        } else {
            Map<Integer, String> pageSlots = ladderSlots.get(page);
            if (pageSlots == null || !pageSlots.containsKey(slot)) return;

            NormalLadder ladder = LadderManager.getInstance().getLadder(pageSlots.get(slot));
            if (ladder == null) {
                update();
                return;
            }

            onLadderClick(player, ladder, page, e);
        }
    }
}
