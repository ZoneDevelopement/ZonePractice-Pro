package dev.nandi0813.practice.manager.gui;

import dev.nandi0813.practice.manager.backend.GUIFile;
import dev.nandi0813.practice.manager.ladder.LadderManager;
import dev.nandi0813.practice.manager.ladder.abstraction.normal.NormalLadder;
import dev.nandi0813.practice.util.InventoryUtil;
import dev.nandi0813.practice.util.PageUtil;
import java.util.*;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

public abstract class PagedLadderGui extends GUI {

    private static final int SPACES = 45;
    private static final int CATEGORY_SPACES = 36;

    private final Map<Integer, Map<Integer, String>> ladderSlots = new HashMap<>();
    private final Map<Integer, LadderCategory> pageCategories = new HashMap<>();
    private final Map<Integer, Integer> categoryLocalPages = new HashMap<>();
    private final Map<Integer, Integer> tabSlotPages = new HashMap<>();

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

    /** Whether ladders are split into the tabs under getConfigPath() + ".CATEGORIES". */
    protected boolean usesCategories() {
        return false;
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

        Map<Integer, LadderCategory> previousCategories = new HashMap<>(pageCategories);
        pageCategories.clear();
        categoryLocalPages.clear();
        tabSlotPages.clear();
        List<LadderCategory> categories = usesCategories() ? loadCategories(ladders) : List.of();
        if (!categories.isEmpty()) {
            buildCategoryPages(categories, previousCategories);
            return;
        }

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

    private List<LadderCategory> loadCategories(List<NormalLadder> listed) {
        ConfigurationSection section = GUIFile.getConfig().getConfigurationSection(getConfigPath() + ".CATEGORIES");
        if (section == null) return List.of();

        List<LadderCategory> categories = new ArrayList<>();
        Set<String> assigned = new HashSet<>();
        Set<Integer> usedSlots = new HashSet<>();
        for (String key : section.getKeys(false)) {
            ConfigurationSection cs = section.getConfigurationSection(key);
            if (cs == null) continue;

            List<NormalLadder> categoryLadders = new ArrayList<>();
            for (String name : cs.getStringList("LADDERS")) {
                assigned.add(name.toLowerCase(Locale.ROOT));
                for (NormalLadder ladder : listed) {
                    if (ladder.getName().equalsIgnoreCase(name) && !categoryLadders.contains(ladder))
                        categoryLadders.add(ladder);
                }
            }

            int slot = cs.getInt("SLOT", -1);
            if (categoryLadders.isEmpty() || slot < 0 || slot > 8 || !usedSlots.add(slot)) continue;
            categories.add(new LadderCategory(
                    cs.getString("DISPLAY-NAME", key),
                    slot,
                    Material.matchMaterial(cs.getString("ICON-MATERIAL", "")),
                    Material.matchMaterial(cs.getString("SELECTED-ICON-MATERIAL", "")),
                    categoryLadders));
        }
        if (categories.isEmpty()) return categories;

        String otherPath = getConfigPath() + ".OTHER-CATEGORY";
        if (GUIFile.getConfig().getBoolean(otherPath + ".ENABLED", true)) {
            List<NormalLadder> others = new ArrayList<>();
            for (NormalLadder ladder : listed) {
                if (!assigned.contains(ladder.getName().toLowerCase(Locale.ROOT))) others.add(ladder);
            }

            int slot = GUIFile.getConfig().getInt(otherPath + ".SLOT", 8);
            if (!others.isEmpty() && slot >= 0 && slot <= 8 && usedSlots.add(slot)) {
                categories.add(new LadderCategory(
                        GUIFile.getConfig().getString(otherPath + ".DISPLAY-NAME", "Other"),
                        slot,
                        Material.matchMaterial(GUIFile.getConfig().getString(otherPath + ".ICON-MATERIAL", "")),
                        Material.matchMaterial(
                                GUIFile.getConfig().getString(otherPath + ".SELECTED-ICON-MATERIAL", "")),
                        others));
            }
        }
        return categories;
    }

    private void buildCategoryPages(List<LadderCategory> categories, Map<Integer, LadderCategory> previousCategories) {
        Map<Integer, Inventory> existingInventories = new HashMap<>(gui);
        Map<Integer, Inventory> newGui = new HashMap<>();
        Map<Integer, Map<Integer, String>> newLadderSlots = new HashMap<>();

        int page = 1;
        for (LadderCategory category : categories) {
            tabSlotPages.put(category.slot(), page);
            int localPages = Math.max(1, (category.ladders().size() + CATEGORY_SPACES - 1) / CATEGORY_SPACES);
            for (int local = 1; local <= localPages; local++, page++) {
                Inventory inventory = existingInventories.get(page);
                LadderCategory previous = previousCategories.get(page);
                String title = getTitle(local).replace("%category%", category.displayName());
                if (inventory == null
                        || inventory.getSize() != 6 * 9
                        || previous == null
                        || !previous.displayName().equals(category.displayName())) {
                    inventory = InventoryUtil.createInventory(title, 6);
                } else {
                    inventory.clear();
                }
                newGui.put(page, inventory);

                for (int i = 0; i < 9; i++) inventory.setItem(i, GUIManager.getFILLER_ITEM());
                for (int i = 45; i < 54; i++) inventory.setItem(i, GUIManager.getFILLER_ITEM());
                for (LadderCategory tab : categories)
                    inventory.setItem(tab.slot(), getCategoryItem(tab, tab == category));

                Map<Integer, String> pageSlots = new HashMap<>();
                int startIndex = (local - 1) * CATEGORY_SPACES;
                int endIndex = Math.min(
                        startIndex + CATEGORY_SPACES, category.ladders().size());
                for (int i = startIndex; i < endIndex; i++) {
                    NormalLadder ladder = category.ladders().get(i);
                    int slot = 9 + (i - startIndex);
                    inventory.setItem(slot, getLadderItem(ladder));
                    pageSlots.put(slot, ladder.getName());
                }
                newLadderSlots.put(page, pageSlots);

                ItemStack left = local == 1
                        ? getFirstPageLeftItem()
                        : GUIFile.getGuiItem(getConfigPath() + ".ICONS.PAGE-LEFT")
                                .replace("%page%", String.valueOf(local - 1))
                                .get();
                inventory.setItem(45, left);

                ItemStack right = local < localPages
                        ? GUIFile.getGuiItem(getConfigPath() + ".ICONS.PAGE-RIGHT")
                                .replace("%page%", String.valueOf(local + 1))
                                .get()
                        : GUIManager.getFILLER_ITEM();
                inventory.setItem(53, right);

                pageCategories.put(page, category);
                categoryLocalPages.put(page, local);
            }
        }

        ladderSlots.clear();
        ladderSlots.putAll(newLadderSlots);

        replacePages(newGui);
    }

    private ItemStack getCategoryItem(LadderCategory category, boolean selected) {
        GUIItem item =
                GUIFile.getGuiItem(getConfigPath() + (selected ? ".ICONS.SELECTED-CATEGORY" : ".ICONS.CATEGORY"));
        Material material = selected && category.selectedIcon() != null ? category.selectedIcon() : category.icon();
        if (material != null) item.setMaterial(material);
        return item.replace("%category%", category.displayName())
                .replace("%ladders%", String.valueOf(category.ladders().size()))
                .get();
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

        LadderCategory category = pageCategories.get(page);
        if (category != null) {
            int local = categoryLocalPages.getOrDefault(page, 1);
            if (slot < 9) {
                Integer target = tabSlotPages.get(slot);
                if (target != null && target != page - local + 1) open(player, target);
                return;
            }
            if (slot == 45) {
                if (local == 1) onFirstPageBack(player);
                else open(player, page - 1);
                return;
            }
            if (slot == 53) {
                if (pageCategories.get(page + 1) == category) open(player, page + 1);
                return;
            }
        } else if (slot == 45) {
            if (page == 1) {
                onFirstPageBack(player);
            } else if (gui.containsKey(page - 1)) {
                open(player, page - 1);
            }
            return;
        } else if (slot == 53) {
            if (gui.containsKey(page + 1)) {
                open(player, page + 1);
            }
            return;
        }

        Map<Integer, String> pageSlots = ladderSlots.get(page);
        if (pageSlots == null || !pageSlots.containsKey(slot)) return;

        NormalLadder ladder = LadderManager.getInstance().getLadder(pageSlots.get(slot));
        if (ladder == null) {
            update();
            return;
        }

        onLadderClick(player, ladder, page, e);
    }

    public record LadderCategory(
            String displayName, int slot, Material icon, Material selectedIcon, List<NormalLadder> ladders) {}
}
