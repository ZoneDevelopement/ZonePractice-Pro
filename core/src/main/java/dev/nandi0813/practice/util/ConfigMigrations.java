package dev.nandi0813.practice.util;

import dev.dejvokep.boostedyaml.settings.updater.UpdaterSettings;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

public final class ConfigMigrations {

    // User-owned sections: kept exactly as the server owner wrote them on every update.
    private static final Map<String, Set<String>> PROTECTED = Map.of(
            "groups.yml", Set.of("GROUPS"),
            "divisions.yml", Set.of("DIVISIONS"),
            "sidebar.yml", Set.of("GROUP-EXTENSIONS"),
            "config.yml",
                    Set.of(
                            "QUEUE.UNRANKED.SELECTOR-GUI.CATEGORIES",
                            "QUEUE.UNRANKED.SELECTOR-GUI.CATEGORY-SELECTOR-SLOTS",
                            "QUEUE.RANKED.SELECTOR-GUI.CATEGORIES",
                            "QUEUE.RANKED.SELECTOR-GUI.CATEGORY-SELECTOR-SLOTS"),
            "guis.yml",
                    Set.of(
                            "GUIS.PLAYER-SETTINGS.CUSTOM-ITEMS",
                            "GUIS.DUEL-SETTINGS.CUSTOM-ITEMS",
                            "GUIS.COSMETICS.HUB.ADDON-SLOTS",
                            "GUIS.FFA.LADDER-SELECTOR.LADDER-SLOTS",
                            "GUIS.KIT-EDITOR.LADDER-SELECTOR.CATEGORIES"),
            "inventories.yml",
                    Set.of(
                            "LOBBY-BASIC.EXTRA",
                            "PARTY.EXTRA",
                            "QUEUE.MATCH.EXTRA",
                            "QUEUE.EVENT.EXTRA",
                            "SPECTATOR.LOBBY.EXTRA",
                            "SPECTATOR.MATCH.EXTRA",
                            "SPECTATOR.EVENT.EXTRA",
                            "SPECTATOR.FFA.EXTRA",
                            "STAFF-MODE.EXTRA"),
            "playerkit.yml",
                    Set.of(
                            "GUI.MAIN-ARMOR.ICONS.HELMETS",
                            "GUI.MAIN-ARMOR.ICONS.CHESTPLATES",
                            "GUI.MAIN-ARMOR.ICONS.LEGGINGS",
                            "GUI.MAIN-ARMOR.ICONS.BOOTS",
                            "DISABLED-ENCHANTS"));

    private ConfigMigrations() {}

    public static Set<String> getProtected(String fileName) {
        return PROTECTED.getOrDefault(fileName, Set.of());
    }

    public static void apply(String fileName, String bundledVersion, UpdaterSettings.Builder builder) {
        builder.addIgnoredRoutes(bundledVersion, getProtected(fileName), '.');

        // Register a change under the VERSION it ships in, e.g. rename(builder, 87, "OLD.KEY", "NEW.KEY").
        switch (fileName) {
            case "language.yml" -> {
                rename(builder, 66, "EVENT.MAP-SCAN.ENDERPEARL-COOLDOWN", "EVENT.ENDERPEARL-COOLDOWN");
                rename(builder, 84, "ACTION-BAR.MATCH", "ACTION-BAR.MATCH-DUEL");
            }
            case "guis.yml" -> {
                // The effect editor texts moved to GUIS.EFFECT-EDITOR; builds at VERSION 85 had them here.
                remove(builder, 86, "GUIS.SETUP.LADDER.EFFECTS");
                String settings = "GUIS.SETUP.LADDER.SETTINGS.";
                rename(builder, 97, settings + "ICONS.PILLARS-CRAFTING", settings + "ICONS.CRAFTING");
                rename(builder, 97, settings + "SETTING-NAMES.PILLARS_CRAFTING", settings + "SETTING-NAMES.CRAFTING");
            }
            default -> {}
        }
    }

    public static void rename(UpdaterSettings.Builder builder, int version, String from, String to) {
        builder.addRelocation(String.valueOf(version), from, to, '.');
    }

    public static void remove(UpdaterSettings.Builder builder, int version, String route) {
        builder.addCustomLogic(String.valueOf(version), document -> document.remove(route));
    }

    public static void changeDefault(
            UpdaterSettings.Builder builder, int version, String route, Object oldValue, Object newValue) {
        builder.addCustomLogic(String.valueOf(version), document -> {
            if (Objects.equals(document.get(route), oldValue)) document.set(route, newValue);
        });
    }
}
