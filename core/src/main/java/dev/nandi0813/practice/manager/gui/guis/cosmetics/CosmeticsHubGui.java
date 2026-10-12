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
import java.util.Map;
import org.bukkit.Material;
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
 * Addon categories registered through the API are placed in the rows below.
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

    private final Profile profile;
    private final int rows;
    private final Map<Integer, CosmeticCategory> addonSlots = new HashMap<>();

    public CosmeticsHubGui(Profile profile) {
        super(GUIType.Cosmetics_Hub);
        this.profile = profile;
        this.rows = calculateRows(countVisibleCategories());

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
        finalLore.add("");
        finalLore.add("<gray>Active layout: <yellow>" + (active != null ? active.getName() : "<red>None"));
        finalLore.add("<gray>Saved layouts: <yellow>"
                + profile.getCosmeticsData().getShieldLayouts().size());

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
        finalLore.add("");
        finalLore.add("<gray>Active effect: <yellow>" + (active != null ? active.getDisplayName() : "<red>None"));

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
        finalLore.add("");
        finalLore.add("<gray>Active item: <yellow>" + formatName(active == null ? "NONE" : active.name()));

        GUIItem item = new GUIItem(name, mat, finalLore);
        item.setGlowing(GUIFile.getConfig().getBoolean("GUIS.COSMETICS.HUB.BUTTONS.LOBBY-ITEMS.GLOW", false));
        return item.get();
    }

    // Addon categories
    private Player getViewer() {
        return profile.getPlayer().getPlayer();
    }

    private int countVisibleCategories() {
        Player viewer = getViewer();
        if (viewer == null) return 0;

        int count = 0;
        for (CosmeticCategory category : CosmeticsRegistryImpl.getInstance().getCategories()) {
            if (CosmeticsRegistryImpl.getInstance().getIcon(category, viewer) != null) count++;
        }
        return count;
    }

    private static int calculateRows(int addonCount) {
        if (addonCount == 0) return BASE_ROWS;

        int addonRows = (addonCount + ADDON_COLUMNS - 1) / ADDON_COLUMNS;
        return Math.min(MAX_ROWS, BASE_ROWS + addonRows);
    }

    private void placeAddonCategories(Inventory inv) {
        addonSlots.clear();
        Player viewer = getViewer();
        if (viewer == null) return;

        int capacity = (rows - BASE_ROWS) * ADDON_COLUMNS;
        int index = 0;
        for (CosmeticCategory category : CosmeticsRegistryImpl.getInstance().getCategories()) {
            ItemStack icon = CosmeticsRegistryImpl.getInstance().getIcon(category, viewer);
            if (icon == null) continue;

            if (index >= capacity) {
                if (capacity > 0 && !addonOverflowWarned) {
                    addonOverflowWarned = true;
                    ZonePractice.getInstance()
                            .getLogger()
                            .warning(
                                    "Cosmetics hub has no room for more addon categories; extra categories are hidden.");
                }
                break;
            }

            int slot = (FIRST_ADDON_ROW + index / ADDON_COLUMNS) * 9 + 1 + index % ADDON_COLUMNS;
            inv.setItem(slot, icon);
            addonSlots.put(slot, category);
            index++;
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
        if (raw == null) return "None";
        String lower = raw.replace('_', ' ').toLowerCase();
        return Character.toUpperCase(lower.charAt(0)) + lower.substring(1);
    }
}
