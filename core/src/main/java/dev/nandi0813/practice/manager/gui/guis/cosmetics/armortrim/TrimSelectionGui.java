package dev.nandi0813.practice.manager.gui.guis.cosmetics.armortrim;

import dev.nandi0813.practice.manager.backend.GUIFile;
import dev.nandi0813.practice.manager.gui.GUI;
import dev.nandi0813.practice.manager.gui.GUIItem;
import dev.nandi0813.practice.manager.gui.GUIType;
import dev.nandi0813.practice.manager.profile.Profile;
import dev.nandi0813.practice.manager.profile.cosmetics.armortrim.ArmorSlot;
import dev.nandi0813.practice.manager.profile.cosmetics.armortrim.ArmorTrimTier;
import dev.nandi0813.practice.util.Common;
import dev.nandi0813.practice.util.InventoryUtil;
import dev.nandi0813.practice.util.StringUtil;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

/** Picks the trim pattern or trim material of one armor piece. The constructor calls the abstract methods. */
abstract class TrimSelectionGui<T> extends GUI {

    /** Subclasses keep this in a static field, so a config reload does not move the slots. */
    protected record Layout(ItemStack filler, ItemStack back, int rows, int backSlot, int startSlot) {

        static Layout load(String kind) {
            String path = "GUIS.COSMETICS." + kind.toUpperCase(Locale.ROOT) + "-SELECTION.";
            ItemStack back = GUIFile.getGuiItem("GUIS.COSMETICS.ICONS.BACK-TO").get();
            return new Layout(
                    GUIFile.getGuiItem("GENERAL-FILLER-ITEM").get(),
                    back == null ? new ItemStack(Material.ARROW) : back,
                    GUIFile.getConfig().getInt(path + "INVENTORY-ROWS", 5),
                    GUIFile.getConfig().getInt(path + "BACK-SLOT", 36),
                    GUIFile.getConfig().getInt(path + "START-SLOT", 10));
        }
    }

    protected final Profile profile;
    protected final ArmorSlot armorSlot;
    private final GUI backToGui;
    private final Layout layout;
    /** "Pattern" or "Material" */
    private final String kind;

    private final String path;
    private final String itemPath;
    private final String defaultItemName;
    private final Map<Integer, T> optionBySlot = new HashMap<>();

    protected TrimSelectionGui(
            GUIType type,
            Profile profile,
            ArmorSlot armorSlot,
            GUI backToGui,
            Layout layout,
            String kind,
            String defaultItemName) {
        super(type);
        this.profile = profile;
        this.armorSlot = armorSlot;
        this.backToGui = backToGui;
        this.layout = layout;
        this.kind = kind;
        this.path = "GUIS.COSMETICS." + kind.toUpperCase(Locale.ROOT) + "-SELECTION.";
        this.itemPath = path + kind.toUpperCase(Locale.ROOT) + "-ITEM.";
        this.defaultItemName = defaultItemName;

        String title = GUIFile.getConfig()
                .getString(path + "INVENTORY-TITLE", "<dark_gray>Select " + kind + " - %armor%")
                .replace("%armor%", armorSlot.getDisplayName());
        this.gui.put(1, InventoryUtil.createInventory(title, layout.rows()));
        build();
    }

    protected abstract List<T> getOptions();

    protected abstract String getId(T option);

    protected abstract T getSelected(ArmorTrimTier tier);

    protected abstract void select(ArmorTrimTier tier, T option);

    protected abstract Material getIcon(String id);

    @Override
    public void build() {
        update();
    }

    @Override
    public void update() {
        Inventory inventory = gui.get(1);
        inventory.clear();
        optionBySlot.clear();

        for (int i = 0; i < inventory.getSize(); i++) {
            inventory.setItem(i, layout.filler());
        }

        inventory.setItem(layout.backSlot(), layout.back());

        ArmorTrimTier tier = profile.getCosmeticsData().getActiveTier();
        int slot = layout.startSlot();
        for (T option : getOptions()) {
            while (slot % 9 == 0 || slot % 9 == 8) slot++;
            if (slot >= inventory.getSize()) break;

            optionBySlot.put(slot, option);
            inventory.setItem(slot, buildItem(profile.getPlayer().getPlayer(), tier, option));
            slot++;
        }

        updatePlayers();
    }

    @Override
    public void handleClickEvent(InventoryClickEvent e) {
        e.setCancelled(true);

        Player player = (Player) e.getWhoClicked();
        int slot = e.getRawSlot();

        if (slot == layout.backSlot()) {
            backToGui.update(true);
            backToGui.open(player);
            return;
        }

        T option = optionBySlot.get(slot);
        if (option == null) return;

        ArmorTrimTier tier = profile.getCosmeticsData().getActiveTier();
        if (!player.hasPermission(tier.getPermissionNode())) {
            Common.sendMMMessage(
                    player,
                    GUIFile.getConfig()
                            .getString(
                                    "GUIS.COSMETICS.TIER-PERMISSION-DENIED-MESSAGE",
                                    "<red>You do not have permission for this armor tier."));
            return;
        }

        if (!player.hasPermission(getPermission(getId(option)))) {
            Common.sendMMMessage(
                    player,
                    GUIFile.getConfig()
                            .getString(
                                    "GUIS.COSMETICS." + kind.toUpperCase(Locale.ROOT) + "-PERMISSION-DENIED-MESSAGE",
                                    "<red>You do not have permission to use this trim " + kind.toLowerCase(Locale.ROOT)
                                            + "."));
            return;
        }

        profile.getCosmeticsData().setTrimPresetId(null);
        select(tier, option);
        profile.save();
        update(true);
    }

    private String getPermission(String id) {
        return "zpp.cosmetics.armortrim." + kind.toLowerCase(Locale.ROOT) + "." + id;
    }

    private ItemStack buildItem(Player player, ArmorTrimTier tier, T option) {
        String id = getId(option);
        String permission = getPermission(id);
        boolean unlocked = player != null && player.hasPermission(permission);

        T selected = getSelected(tier);
        boolean active = selected != null && getId(selected).equalsIgnoreCase(id);

        GUIItem item = new GUIItem(getIcon(id));
        item.setName(GUIFile.getConfig()
                .getString(itemPath + "NAME", defaultItemName)
                .replace("%" + kind.toLowerCase(Locale.ROOT) + "_name%", StringUtil.getNormalizedName(id)));

        List<String> lore = new ArrayList<>();
        for (String line : GUIFile.getConfig().getStringList(itemPath + "LORE")) {
            lore.add(line.replace("%state%", GUIFile.getString(path + (active ? "STATE-ACTIVE" : "STATE-INACTIVE")))
                    .replace("%access%", GUIFile.getString(path + (unlocked ? "ACCESS-UNLOCKED" : "ACCESS-LOCKED")))
                    .replace("%permission%", permission));
        }
        item.setLore(lore);
        item.setGlowing(active);

        return item.get();
    }

    protected static Material resolveMaterial(String name, Material fallback) {
        try {
            return Material.valueOf(name);
        } catch (IllegalArgumentException ignored) {
            return fallback;
        }
    }
}
