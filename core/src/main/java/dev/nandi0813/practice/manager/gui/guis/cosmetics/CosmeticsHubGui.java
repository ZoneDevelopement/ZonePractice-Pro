package dev.nandi0813.practice.manager.gui.guis.cosmetics;

import dev.nandi0813.api.Interface.CosmeticCategory;
import dev.nandi0813.practice.ZonePractice;
import dev.nandi0813.practice.manager.api.CosmeticsRegistryImpl;
import dev.nandi0813.practice.manager.backend.GUIFile;
import dev.nandi0813.practice.manager.gui.GUI;
import dev.nandi0813.practice.manager.gui.GUIItem;
import dev.nandi0813.practice.manager.gui.GUIType;
import dev.nandi0813.practice.manager.gui.guis.cosmetics.armortrim.ArmorTrimMainGui;
import dev.nandi0813.practice.manager.gui.guis.cosmetics.deatheffect.DeathEffectsGui;
import dev.nandi0813.practice.manager.gui.guis.cosmetics.shield.ShieldLayoutListGui;
import dev.nandi0813.practice.manager.profile.Profile;
import dev.nandi0813.practice.manager.profile.cosmetics.CosmeticsData;
import dev.nandi0813.practice.manager.profile.cosmetics.deatheffect.DeathEffect;
import dev.nandi0813.practice.manager.profile.cosmetics.shield.ShieldLayout;
import dev.nandi0813.practice.util.InventoryUtil;
import dev.nandi0813.practice.util.ItemCreateUtil;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

/**
 * Main cosmetics hub. Opens from the lobby hotbar item or /cosmetics command.
 * Four navigation buttons lead to sub-GUIs:
 *  • Armor Trims  (existing CosmeticsGui)
 *  • Shield       (new ShieldCosmeticsGui)
 *  • Lobby Items  (new LobbyItemsGui)
 *  • Kill Effects (new KillEffectGui)
 * Addon categories registered through the API are placed in the rows below, or in the slots set under GUIS.COSMETICS.HUB.ADDON-SLOTS in guis.yml.
 */
public class CosmeticsHubGui extends GUI {

    private static final ItemStack FILLER_ITEM =
            GUIFile.getGuiItem("GENERAL-FILLER-ITEM").get();

    private static final int BASE_ROWS = 3;
    private static final int MAX_ROWS = 6;
    private static final int ADDON_COLUMNS = 7;
    private static final int FIRST_ADDON_ROW = 2;

    private static boolean addonOverflowWarned = false;

    private static final int TRIMS_SLOT = 10;
    private static final int SHIELD_SLOT = 12;
    private static final int LOBBY_ITEMS_SLOT = 14;
    private static final int KILL_EFF_SLOT = 16;

    private static final Set<Integer> BUILT_IN_SLOTS = Set.of(TRIMS_SLOT, SHIELD_SLOT, LOBBY_ITEMS_SLOT, KILL_EFF_SLOT);
    private static final Set<String> invalidSlotWarned = ConcurrentHashMap.newKeySet();

    private final Profile profile;
    private final Map<String, Integer> pinnedSlots;
    private final int rows;
    private final Map<Integer, CosmeticCategory> addonSlots = new HashMap<>();

    public CosmeticsHubGui(Profile profile) {
        super(GUIType.Cosmetics_Hub);
        this.profile = profile;
        this.pinnedSlots = readPinnedSlots();
        this.rows = calculateRows();

        String title = GUIFile.getConfig().getString("GUIS.COSMETICS.HUB.TITLE", "<dark_gray>✦ Cosmetics");
        this.gui.put(1, InventoryUtil.createInventory(title, rows));
        build();
    }

    @Override
    public void build() {
        update();
    }

    @Override
    public void update() {
        Inventory inv = gui.get(1);
        inv.clear();
        for (int i = 0; i < inv.getSize(); i++) inv.setItem(i, FILLER_ITEM);

        inv.setItem(TRIMS_SLOT, buildTrimsButton());
        inv.setItem(SHIELD_SLOT, buildShieldButton());
        inv.setItem(LOBBY_ITEMS_SLOT, buildLobbyItemsButton());
        inv.setItem(KILL_EFF_SLOT, buildKillEffectButton());
        placeAddonCategories(inv);

        updatePlayers();
    }

    @Override
    public void handleClickEvent(InventoryClickEvent e) {
        e.setCancelled(true);
        Player player = (Player) e.getWhoClicked();
        int slot = e.getRawSlot();

        switch (slot) {
            case TRIMS_SLOT -> new ArmorTrimMainGui(profile, this).open(player);
            case SHIELD_SLOT -> new ShieldLayoutListGui(profile, this).open(player);
            case LOBBY_ITEMS_SLOT -> new LobbyItemsGui(profile, this).open(player);
            case KILL_EFF_SLOT -> new DeathEffectsGui(profile, this).open(player);
            default -> {
                CosmeticCategory category = addonSlots.get(slot);
                if (category != null) CosmeticsRegistryImpl.getInstance().click(category, player);
            }
        }
    }

    // Button builders
    private ItemStack buildTrimsButton() {
        String name =
                GUIFile.getConfig().getString("GUIS.COSMETICS.HUB.BUTTONS.ARMOR-TRIMS.NAME", "<gold>✦ Armor Trims");
        Material mat = safeMaterial(
                GUIFile.getConfig().getString("GUIS.COSMETICS.HUB.BUTTONS.ARMOR-TRIMS.MATERIAL"),
                Material.DIAMOND_CHESTPLATE);
        List<String> lore = getOrDefaultLore(
                "GUIS.COSMETICS.HUB.BUTTONS.ARMOR-TRIMS.LORE",
                List.of("<gray>Customize your armor tier,", "<gray>trim patterns and materials."));

        GUIItem item = new GUIItem(name, mat, lore);
        item.setGlowing(GUIFile.getConfig().getBoolean("GUIS.COSMETICS.HUB.BUTTONS.ARMOR-TRIMS.GLOW", true));
        return ItemCreateUtil.hideItemFlags(item.get());
    }

    private ItemStack buildShieldButton() {
        String name = GUIFile.getConfig().getString("GUIS.COSMETICS.HUB.BUTTONS.SHIELD.NAME", "<blue>✦ Shield");
        Material mat = safeMaterial(
                GUIFile.getConfig().getString("GUIS.COSMETICS.HUB.BUTTONS.SHIELD.MATERIAL"), Material.SHIELD);
        List<String> lore = getOrDefaultLore(
                "GUIS.COSMETICS.HUB.BUTTONS.SHIELD.LORE",
                List.of(
                        "<gray>Design your shield with any",
                        "<gray>color and pattern combination.",
                        "<gray>Save multiple layouts."));

        ShieldLayout active = profile.getCosmeticsData().getActiveShieldLayout();
        List<String> finalLore = new ArrayList<>(lore);
        List<String> optionalLore = new ArrayList<>();
        CosmeticsHubLoreUtil.addOptionalLoreLine(
                optionalLore,
                GUIFile.getString("GUIS.COSMETICS.HUB.TEXT.ACTIVE-LAYOUT"),
                "%layout%",
                active != null ? active.getName() : GUIFile.getString("GUIS.COSMETICS.HUB.TEXT.ACTIVE-LAYOUT-NONE"));
        CosmeticsHubLoreUtil.addOptionalLoreLine(
                optionalLore,
                GUIFile.getString("GUIS.COSMETICS.HUB.TEXT.SAVED-LAYOUTS"),
                "%count%",
                String.valueOf(profile.getCosmeticsData().getShieldLayouts().size()));
        CosmeticsHubLoreUtil.appendOptionalLore(finalLore, optionalLore);

        GUIItem item = new GUIItem(name, mat, finalLore);
        item.setGlowing(GUIFile.getConfig().getBoolean("GUIS.COSMETICS.HUB.BUTTONS.SHIELD.GLOW", false));
        return item.get();
    }

    private ItemStack buildKillEffectButton() {
        String name =
                GUIFile.getConfig().getString("GUIS.COSMETICS.HUB.BUTTONS.KILL-EFFECTS.NAME", "<red>✦ Death Effects");
        Material mat = safeMaterial(
                GUIFile.getConfig().getString("GUIS.COSMETICS.HUB.BUTTONS.KILL-EFFECTS.MATERIAL"),
                Material.BLAZE_POWDER);
        List<String> lore = getOrDefaultLore(
                "GUIS.COSMETICS.HUB.BUTTONS.KILL-EFFECTS.LORE",
                List.of("<gray>Choose a particle effect", "<gray>that plays when you kill someone."));

        DeathEffect active = profile.getCosmeticsData().getDeathEffect();
        List<String> finalLore = new ArrayList<>(lore);
        List<String> optionalLore = new ArrayList<>();
        CosmeticsHubLoreUtil.addOptionalLoreLine(
                optionalLore,
                GUIFile.getString("GUIS.COSMETICS.HUB.TEXT.ACTIVE-EFFECT"),
                "%effect%",
                active != null
                        ? active.getDisplayName()
                        : GUIFile.getString("GUIS.COSMETICS.HUB.TEXT.ACTIVE-EFFECT-NONE"));
        CosmeticsHubLoreUtil.appendOptionalLore(finalLore, optionalLore);

        GUIItem item = new GUIItem(name, mat, finalLore);
        item.setGlowing(GUIFile.getConfig().getBoolean("GUIS.COSMETICS.HUB.BUTTONS.KILL-EFFECTS.GLOW", false));
        return item.get();
    }

    private ItemStack buildLobbyItemsButton() {
        String name =
                GUIFile.getConfig().getString("GUIS.COSMETICS.HUB.BUTTONS.LOBBY-ITEMS.NAME", "<aqua>✦ Lobby Items");
        Material mat = safeMaterial(
                GUIFile.getConfig().getString("GUIS.COSMETICS.HUB.BUTTONS.LOBBY-ITEMS.MATERIAL"), Material.ELYTRA);
        List<String> lore = getOrDefaultLore(
                "GUIS.COSMETICS.HUB.BUTTONS.LOBBY-ITEMS.LORE",
                List.of("<gray>Select movement cosmetics", "<gray>for your lobby loadout."));

        CosmeticsData.LobbyItemType active = profile.getCosmeticsData().getLobbyItemType();
        List<String> finalLore = new ArrayList<>(lore);
        List<String> optionalLore = new ArrayList<>();
        CosmeticsHubLoreUtil.addOptionalLoreLine(
                optionalLore,
                GUIFile.getString("GUIS.COSMETICS.HUB.TEXT.ACTIVE-ITEM"),
                "%item%",
                formatName(active == null ? null : active.name()));
        CosmeticsHubLoreUtil.appendOptionalLore(finalLore, optionalLore);

        GUIItem item = new GUIItem(name, mat, finalLore);
        item.setGlowing(GUIFile.getConfig().getBoolean("GUIS.COSMETICS.HUB.BUTTONS.LOBBY-ITEMS.GLOW", false));
        return item.get();
    }

    // Addon categories
    private Player getViewer() {
        return profile.getPlayer().getPlayer();
    }

    private static Map<String, Integer> readPinnedSlots() {
        Map<String, Integer> pinned = new HashMap<>();
        ConfigurationSection section = GUIFile.getConfig().getConfigurationSection("GUIS.COSMETICS.HUB.ADDON-SLOTS");
        if (section == null) return pinned;

        for (String id : section.getKeys(false)) {
            int slot = section.getInt(id, -1);
            if (!section.isInt(id) || slot < 0 || slot >= MAX_ROWS * 9 || BUILT_IN_SLOTS.contains(slot)) {
                if (invalidSlotWarned.add(id)) {
                    ZonePractice.getInstance()
                            .getLogger()
                            .warning("Invalid cosmetics hub slot for addon category '" + id
                                    + "' in guis.yml; using the automatic layout.");
                }
                continue;
            }
            pinned.put(id, slot);
        }
        return pinned;
    }

    private int calculateRows() {
        Player viewer = getViewer();
        if (viewer == null) return BASE_ROWS;

        int autoCount = 0;
        int pinnedRows = 0;
        for (CosmeticCategory category : CosmeticsRegistryImpl.getInstance().getCategories()) {
            if (CosmeticsRegistryImpl.getInstance().getIcon(category, viewer) == null) continue;

            Integer slot = pinnedSlots.get(category.getId());
            if (slot != null) pinnedRows = Math.max(pinnedRows, slot / 9 + 1);
            else autoCount++;
        }

        int autoRows = autoCount == 0 ? BASE_ROWS : BASE_ROWS + (autoCount + ADDON_COLUMNS - 1) / ADDON_COLUMNS;
        return Math.min(MAX_ROWS, Math.max(autoRows, pinnedRows));
    }

    private void placeAddonCategories(Inventory inv) {
        addonSlots.clear();
        Player viewer = getViewer();
        if (viewer == null) return;

        List<CosmeticCategory> automatic = new ArrayList<>();
        Map<CosmeticCategory, ItemStack> icons = new HashMap<>();
        for (CosmeticCategory category : CosmeticsRegistryImpl.getInstance().getCategories()) {
            ItemStack icon = CosmeticsRegistryImpl.getInstance().getIcon(category, viewer);
            if (icon == null) continue;
            icons.put(category, icon);

            Integer slot = pinnedSlots.get(category.getId());
            if (slot != null && slot < inv.getSize() && !addonSlots.containsKey(slot)) {
                inv.setItem(slot, icon);
                addonSlots.put(slot, category);
            } else {
                automatic.add(category);
            }
        }

        int capacity = (rows - BASE_ROWS) * ADDON_COLUMNS;
        int position = 0;
        for (CosmeticCategory category : automatic) {
            int slot = -1;
            while (position < capacity) {
                int candidate = (FIRST_ADDON_ROW + position / ADDON_COLUMNS) * 9 + 1 + position % ADDON_COLUMNS;
                position++;
                if (!addonSlots.containsKey(candidate)) {
                    slot = candidate;
                    break;
                }
            }

            if (slot == -1) {
                if (capacity > 0 && !addonOverflowWarned) {
                    addonOverflowWarned = true;
                    ZonePractice.getInstance()
                            .getLogger()
                            .warning(
                                    "Cosmetics hub has no room for more addon categories; extra categories are hidden.");
                }
                break;
            }

            inv.setItem(slot, icons.get(category));
            addonSlots.put(slot, category);
        }
    }

    // Helpers
    private List<String> getOrDefaultLore(String key, List<String> defaults) {
        List<String> lore = GUIFile.getConfig().getStringList(key);
        return lore.isEmpty() ? defaults : lore;
    }

    private static Material safeMaterial(String name, Material fallback) {
        if (name == null || name.isBlank()) return fallback;
        try {
            return Material.valueOf(name.toUpperCase());
        } catch (Exception ignored) {
            return fallback;
        }
    }

    private static String formatName(String raw) {
        if (raw == null || raw.isBlank() || raw.equalsIgnoreCase("NONE")) {
            return GUIFile.getString("GUIS.COSMETICS.HUB.TEXT.NONE");
        }

        String lower = raw.replace('_', ' ').toLowerCase(Locale.ROOT);
        return Character.toUpperCase(lower.charAt(0)) + lower.substring(1);
    }
}
