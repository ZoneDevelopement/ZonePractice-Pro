package dev.nandi0813.practice.manager.profile.cosmetics.preset;

import dev.nandi0813.practice.ZonePractice;
import dev.nandi0813.practice.manager.profile.cosmetics.CosmeticsData;
import dev.nandi0813.practice.manager.profile.cosmetics.armortrim.ArmorSlot;
import dev.nandi0813.practice.manager.profile.cosmetics.shield.ShieldLayout;
import dev.nandi0813.practice.util.Common;
import io.papermc.paper.registry.RegistryAccess;
import io.papermc.paper.registry.RegistryKey;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.bukkit.Bukkit;
import org.bukkit.DyeColor;
import org.bukkit.Keyed;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.meta.trim.ArmorTrim;
import org.bukkit.inventory.meta.trim.TrimMaterial;
import org.bukkit.inventory.meta.trim.TrimPattern;
import org.bukkit.permissions.Permission;
import org.bukkit.permissions.PermissionDefault;
import org.bukkit.plugin.PluginManager;

public enum CosmeticPresetManager {
    ;

    private static final String TRIM_PATH = "ARMOR-TRIMS";
    private static final String SHIELD_PATH = "SHIELDS";
    private static final ArmorSlot[] ARMOR_SLOTS = {
        ArmorSlot.HELMET, ArmorSlot.CHESTPLATE, ArmorSlot.LEGGINGS, ArmorSlot.BOOTS
    };

    private static final Map<String, TrimPreset> TRIM_PRESETS = new LinkedHashMap<>();
    private static final Map<String, ShieldPreset> SHIELD_PRESETS = new LinkedHashMap<>();

    private static final Set<String> TRIM_KEYS = new HashSet<>();
    private static final Set<String> SHIELD_KEYS = new HashSet<>();
    private static final Object FILE_LOCK = new Object();

    public static void load() {
        TRIM_PRESETS.clear();
        SHIELD_PRESETS.clear();
        TRIM_KEYS.clear();
        SHIELD_KEYS.clear();

        YamlConfiguration config;
        synchronized (FILE_LOCK) {
            config = YamlConfiguration.loadConfiguration(getFile());
        }

        ConfigurationSection trims = config.getConfigurationSection(TRIM_PATH);
        if (trims != null) {
            for (String key : trims.getKeys(false)) {
                TRIM_KEYS.add(key.toLowerCase(Locale.ROOT));
                ConfigurationSection section = trims.getConfigurationSection(key);
                if (section == null || !section.getBoolean("ENABLED", true)) continue;

                String id = key.toLowerCase(Locale.ROOT);
                Map<ArmorSlot, ArmorTrim> slotTrims = new EnumMap<>(ArmorSlot.class);
                for (ArmorSlot slot : ARMOR_SLOTS) {
                    String pattern = section.getString(slot.name() + ".PATTERN", section.getString("PATTERN", ""));
                    String material = section.getString(slot.name() + ".MATERIAL", section.getString("MATERIAL", ""));
                    ArmorTrim trim = parseTrim(pattern, material);
                    if (trim != null) slotTrims.put(slot, trim);
                }

                if (slotTrims.isEmpty()) {
                    Common.sendConsoleMMMessage("<red>Armor trim preset '" + key + "' has no valid trims.");
                    continue;
                }

                Material icon = Material.matchMaterial(section.getString("ICON", "DIAMOND_CHESTPLATE"));
                TRIM_PRESETS.put(
                        id,
                        new TrimPreset(
                                id,
                                section.getString("NAME", key),
                                icon == null ? Material.DIAMOND_CHESTPLATE : icon,
                                slotTrims));
            }
        }

        ConfigurationSection shields = config.getConfigurationSection(SHIELD_PATH);
        if (shields != null) {
            for (String key : shields.getKeys(false)) {
                SHIELD_KEYS.add(key.toLowerCase(Locale.ROOT));
                ConfigurationSection section = shields.getConfigurationSection(key);
                if (section == null || !section.getBoolean("ENABLED", true)) continue;

                String id = key.toLowerCase(Locale.ROOT);
                StringBuilder raw = new StringBuilder(id)
                        .append("|")
                        .append(section.getString("BASE-COLOR", "WHITE").toUpperCase(Locale.ROOT));
                for (String layer : section.getStringList("LAYERS")) {
                    String[] parts = layer.split(":", 2);
                    if (parts.length != 2) continue;
                    raw.append("|")
                            .append(parts[0].trim().toUpperCase(Locale.ROOT))
                            .append(":")
                            .append(parts[1].trim());
                }

                ShieldLayout layout = ShieldLayout.deserialise(raw.toString());
                if (layout == null) {
                    Common.sendConsoleMMMessage("<red>Shield preset '" + key + "' is invalid.");
                    continue;
                }

                SHIELD_PRESETS.put(id, new ShieldPreset(id, section.getString("NAME", key), layout));
            }
        }

        registerPermissions();
    }

    private static File getFile() {
        return new File(ZonePractice.getInstance().getDataFolder(), "cosmetic-presets.yml");
    }

    private static void registerPermissions() {
        PluginManager pluginManager = Bukkit.getPluginManager();
        Map<String, Boolean> children = new HashMap<>();

        for (TrimPreset preset : TRIM_PRESETS.values()) {
            registerPermission(pluginManager, preset.permission(), "Use the " + preset.id() + " armor trim preset.");
            children.put(preset.permission(), true);
        }

        for (ShieldPreset preset : SHIELD_PRESETS.values()) {
            registerPermission(pluginManager, preset.permission(), "Use the " + preset.id() + " shield preset.");
            children.put(preset.permission(), true);
        }

        Permission wildcard = pluginManager.getPermission("zpp.cosmetics.preset.*");
        if (wildcard == null) {
            pluginManager.addPermission(new Permission(
                    "zpp.cosmetics.preset.*", "Use all cosmetic presets.", PermissionDefault.OP, children));
        } else {
            wildcard.getChildren().putAll(children);
            wildcard.recalculatePermissibles();
        }
    }

    private static void registerPermission(PluginManager pluginManager, String node, String description) {
        if (pluginManager.getPermission(node) == null) {
            pluginManager.addPermission(new Permission(node, description, PermissionDefault.OP));
        }
    }

    private static ArmorTrim parseTrim(String patternId, String materialId) {
        NamespacedKey patternKey = toKey(patternId);
        NamespacedKey materialKey = toKey(materialId);
        if (patternKey == null || materialKey == null) return null;

        TrimPattern pattern = RegistryAccess.registryAccess()
                .getRegistry(RegistryKey.TRIM_PATTERN)
                .get(patternKey);
        TrimMaterial material = RegistryAccess.registryAccess()
                .getRegistry(RegistryKey.TRIM_MATERIAL)
                .get(materialKey);
        if (pattern == null || material == null) return null;

        return new ArmorTrim(material, pattern);
    }

    private static NamespacedKey toKey(String raw) {
        if (raw == null || raw.isBlank()) return null;

        String normalized = raw.trim().toLowerCase(Locale.ROOT);
        if (!normalized.contains(":")) normalized = "minecraft:" + normalized;
        return NamespacedKey.fromString(normalized);
    }

    public static List<TrimPreset> getTrimPresets() {
        return new ArrayList<>(TRIM_PRESETS.values());
    }

    public static List<ShieldPreset> getShieldPresets() {
        return new ArrayList<>(SHIELD_PRESETS.values());
    }

    public static TrimPreset getActiveTrimPreset(Player player, CosmeticsData data) {
        if (player == null || data == null || data.getTrimPresetId() == null) return null;

        TrimPreset preset = TRIM_PRESETS.get(data.getTrimPresetId());
        return preset != null && player.hasPermission(preset.permission()) ? preset : null;
    }

    public static ShieldPreset getActiveShieldPreset(Player player, CosmeticsData data) {
        if (player == null || data == null || data.getShieldPresetId() == null) return null;

        ShieldPreset preset = SHIELD_PRESETS.get(data.getShieldPresetId());
        return preset != null && player.hasPermission(preset.permission()) ? preset : null;
    }

    public static boolean isTrimIdTaken(String id) {
        return TRIM_KEYS.contains(id);
    }

    public static boolean isShieldIdTaken(String id) {
        return SHIELD_KEYS.contains(id);
    }

    public static void saveTrimPreset(
            String id, String name, Material icon, Map<ArmorSlot, ArmorTrim> trims, Runnable onSaved) {
        Map<String, Object> values = new LinkedHashMap<>();
        values.put("NAME", name);
        values.put("ICON", icon.name());

        ArmorTrim base = null;
        for (ArmorSlot slot : ARMOR_SLOTS) {
            ArmorTrim trim = trims.get(slot);
            if (trim == null) continue;
            if (base == null) {
                base = trim;
                values.put("PATTERN", keyOf(RegistryKey.TRIM_PATTERN, trim.getPattern()));
                values.put("MATERIAL", keyOf(RegistryKey.TRIM_MATERIAL, trim.getMaterial()));
            } else if (!base.equals(trim)) {
                values.put(slot.name() + ".PATTERN", keyOf(RegistryKey.TRIM_PATTERN, trim.getPattern()));
                values.put(slot.name() + ".MATERIAL", keyOf(RegistryKey.TRIM_MATERIAL, trim.getMaterial()));
            }
        }

        TRIM_KEYS.add(id);
        writePreset(TRIM_PATH + "." + id, TRIM_KEYS, id, values, onSaved);
    }

    public static void saveShieldPreset(String id, String name, ShieldLayout layout, Runnable onSaved) {
        List<String> layers = new ArrayList<>();
        for (ShieldLayout.PatternLayer layer : layout.getLayers()) {
            layers.add(layer.color().name() + ":" + keyOf(RegistryKey.BANNER_PATTERN, layer.pattern()));
        }

        Map<String, Object> values = new LinkedHashMap<>();
        values.put("NAME", name);
        values.put("BASE-COLOR", (layout.getBaseColor() != null ? layout.getBaseColor() : DyeColor.WHITE).name());
        values.put("LAYERS", layers);

        SHIELD_KEYS.add(id);
        writePreset(SHIELD_PATH + "." + id, SHIELD_KEYS, id, values, onSaved);
    }

    private static <T extends Keyed> String keyOf(RegistryKey<T> registryKey, T value) {
        NamespacedKey key = RegistryAccess.registryAccess().getRegistry(registryKey).getKeyOrThrow(value);
        return NamespacedKey.MINECRAFT.equals(key.getNamespace()) ? key.getKey() : key.toString();
    }

    private static void writePreset(
            String path, Set<String> keys, String id, Map<String, Object> values, Runnable onSaved) {
        ZonePractice plugin = ZonePractice.getInstance();
        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            synchronized (FILE_LOCK) {
                File file = getFile();
                YamlConfiguration config = YamlConfiguration.loadConfiguration(file);
                values.forEach((key, value) -> config.set(path + "." + key, value));
                try {
                    config.save(file);
                } catch (IOException e) {
                    Common.sendConsoleMMMessage("<red>Could not save cosmetic-presets.yml: " + e.getMessage());
                    Bukkit.getScheduler().runTask(plugin, () -> keys.remove(id));
                    return;
                }
            }

            Bukkit.getScheduler().runTask(plugin, () -> {
                load();
                onSaved.run();
            });
        });
    }
}
