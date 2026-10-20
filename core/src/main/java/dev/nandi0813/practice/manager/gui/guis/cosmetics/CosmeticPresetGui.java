package dev.nandi0813.practice.manager.gui.guis.cosmetics;

import dev.nandi0813.practice.manager.backend.GUIFile;
import dev.nandi0813.practice.manager.gui.GUI;
import dev.nandi0813.practice.manager.gui.GUIType;
import dev.nandi0813.practice.manager.gui.guis.cosmetics.shield.ShieldCosmeticsUtil;
import dev.nandi0813.practice.manager.profile.Profile;
import dev.nandi0813.practice.manager.profile.cosmetics.CosmeticsData;
import dev.nandi0813.practice.manager.profile.cosmetics.armortrim.ArmorSlot;
import dev.nandi0813.practice.manager.profile.cosmetics.preset.CosmeticPresetManager;
import dev.nandi0813.practice.manager.profile.cosmetics.preset.ShieldPreset;
import dev.nandi0813.practice.manager.profile.cosmetics.preset.TrimPreset;
import dev.nandi0813.practice.util.Common;
import dev.nandi0813.practice.util.InventoryUtil;
import dev.nandi0813.practice.util.ItemCreateUtil;
import java.util.ArrayList;
import java.util.List;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ArmorMeta;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.trim.ArmorTrim;

public class CosmeticPresetGui extends GUI {

    public enum Type {
        TRIM,
        SHIELD
    }

    private static final String PATH = "GUIS.COSMETICS.PRESETS.";
    private static final ItemStack FILLER_ITEM =
            GUIFile.getGuiItem("GENERAL-FILLER-ITEM").get();
    private static final ItemStack BACK_ITEM =
            GUIFile.getGuiItem("GUIS.COSMETICS.ICONS.BACK-TO").get();

    private static final int ROWS = 6;
    private static final int BACK_SLOT = 45;
    private static final int CUSTOM_SLOT = 49;
    private static final int[] PRESET_SLOTS = {
        10, 11, 12, 13, 14, 15, 16,
        19, 20, 21, 22, 23, 24, 25,
        28, 29, 30, 31, 32, 33, 34
    };

    private final Profile profile;
    private final Type type;
    private final GUI backToGui;

    public CosmeticPresetGui(Profile profile, Type type, GUI backToGui) {
        super(type == Type.TRIM ? GUIType.Cosmetics_TrimPresets : GUIType.Cosmetics_ShieldPresets);
        this.profile = profile;
        this.type = type;
        this.backToGui = backToGui;

        String title = GUIFile.getString(PATH + (type == Type.TRIM ? "TRIM-TITLE" : "SHIELD-TITLE"));
        this.gui.put(1, InventoryUtil.createInventory(title, ROWS));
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

        for (int i = 0; i < inv.getSize(); i++) {
            inv.setItem(i, FILLER_ITEM);
        }

        Player player = profile.getPlayer().getPlayer();
        String activeId = getActiveId();

        if (type == Type.TRIM) {
            List<TrimPreset> presets = CosmeticPresetManager.getTrimPresets();
            for (int i = 0; i < PRESET_SLOTS.length && i < presets.size(); i++) {
                inv.setItem(PRESET_SLOTS[i], buildTrimItem(presets.get(i), player, activeId));
            }
        } else {
            List<ShieldPreset> presets = CosmeticPresetManager.getShieldPresets();
            for (int i = 0; i < PRESET_SLOTS.length && i < presets.size(); i++) {
                inv.setItem(PRESET_SLOTS[i], buildShieldItem(presets.get(i), player, activeId));
            }
        }

        inv.setItem(CUSTOM_SLOT, GUIFile.getGuiItem(PATH + "CUSTOM-BUTTON").get());
        inv.setItem(BACK_SLOT, BACK_ITEM == null ? new ItemStack(Material.ARROW) : BACK_ITEM);
        updatePlayers();
    }

    @Override
    public void handleClickEvent(InventoryClickEvent e) {
        e.setCancelled(true);

        Player player = (Player) e.getWhoClicked();
        int slot = e.getRawSlot();

        if (slot == BACK_SLOT) {
            backToGui.update(true);
            backToGui.open(player);
            return;
        }

        if (slot == CUSTOM_SLOT) {
            selectPreset(player, null);
            Common.sendMMMessage(player, GUIFile.getString(PATH + "CUSTOM-MESSAGE"));
            return;
        }

        int index = getPresetIndex(slot);
        if (index == -1) {
            return;
        }

        String id;
        String name;
        String permission;
        if (type == Type.TRIM) {
            List<TrimPreset> presets = CosmeticPresetManager.getTrimPresets();
            if (index >= presets.size()) return;
            TrimPreset preset = presets.get(index);
            id = preset.id();
            name = preset.name();
            permission = preset.permission();
        } else {
            List<ShieldPreset> presets = CosmeticPresetManager.getShieldPresets();
            if (index >= presets.size()) return;
            ShieldPreset preset = presets.get(index);
            id = preset.id();
            name = preset.name();
            permission = preset.permission();
        }

        if (!player.hasPermission(permission)) {
            Common.sendMMMessage(player, GUIFile.getString(PATH + "NO-PERMISSION-MESSAGE"));
            return;
        }

        if (id.equals(getActiveId())) {
            selectPreset(player, null);
            Common.sendMMMessage(player, GUIFile.getString(PATH + "CUSTOM-MESSAGE"));
            return;
        }

        selectPreset(player, id);
        Common.sendMMMessage(
                player, GUIFile.getString(PATH + "SELECTED-MESSAGE").replace("%preset%", name));
    }

    private void selectPreset(Player player, String id) {
        CosmeticsData data = profile.getCosmeticsData();
        if (type == Type.TRIM) {
            data.setTrimPresetId(id);
        } else {
            data.setShieldPresetId(id);
        }

        profile.save();
        if (type == Type.SHIELD) {
            ShieldCosmeticsUtil.applyShieldToPlayer(player);
        }
        update(true);
    }

    private String getActiveId() {
        CosmeticsData data = profile.getCosmeticsData();
        return type == Type.TRIM ? data.getTrimPresetId() : data.getShieldPresetId();
    }

    private static int getPresetIndex(int slot) {
        for (int i = 0; i < PRESET_SLOTS.length; i++) {
            if (PRESET_SLOTS[i] == slot) return i;
        }
        return -1;
    }

    private ItemStack buildTrimItem(TrimPreset preset, Player player, String activeId) {
        ItemStack item = new ItemStack(preset.icon());
        ArmorTrim trim = preset.trims()
                .getOrDefault(
                        ArmorSlot.CHESTPLATE, preset.trims().values().iterator().next());
        if (item.getItemMeta() instanceof ArmorMeta armorMeta) {
            armorMeta.setTrim(trim);
            item.setItemMeta(armorMeta);
        }

        boolean unlocked = player != null && player.hasPermission(preset.permission());
        return decorate(item, preset.name(), preset.id().equals(activeId), unlocked);
    }

    private ItemStack buildShieldItem(ShieldPreset preset, Player player, String activeId) {
        ItemStack item = new ItemStack(Material.SHIELD);
        ShieldCosmeticsUtil.applyLayoutToItem(item, preset.layout());

        boolean unlocked = player != null && player.hasPermission(preset.permission());
        return decorate(item, preset.name(), preset.id().equals(activeId), unlocked);
    }

    private static ItemStack decorate(ItemStack item, String name, boolean active, boolean unlocked) {
        String status =
                GUIFile.getString(PATH + (active ? "STATUS-SELECTED" : unlocked ? "STATUS-UNLOCKED" : "STATUS-LOCKED"));
        List<String> lore = new ArrayList<>(GUIFile.getStringList(PATH + "PRESET-LORE"));
        lore.replaceAll(line -> line.replace("%status%", status));

        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.displayName(Common.noItalic(Common.deserializeMiniMessage(name)));
            meta.lore(Common.noItalic(
                    lore.stream().map(Common::deserializeMiniMessage).toList()));
            meta.setEnchantmentGlintOverride(active);
            item.setItemMeta(meta);
        }

        return ItemCreateUtil.hideItemFlags(item);
    }
}
