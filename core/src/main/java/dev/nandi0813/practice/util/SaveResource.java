package dev.nandi0813.practice.util;

import dev.dejvokep.boostedyaml.YamlDocument;
import dev.dejvokep.boostedyaml.dvs.versioning.BasicVersioning;
import dev.dejvokep.boostedyaml.settings.dumper.DumperSettings;
import dev.dejvokep.boostedyaml.settings.general.GeneralSettings;
import dev.dejvokep.boostedyaml.settings.loader.LoaderSettings;
import dev.dejvokep.boostedyaml.settings.updater.UpdaterSettings;
import dev.nandi0813.practice.ZonePractice;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.*;
import java.util.stream.Collectors;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;

public class SaveResource {

    static final String[] ROOT_FILES = {
        "language.yml",
        "sidebar.yml",
        "groups.yml",
        "config.yml",
        "divisions.yml",
        "guis.yml",
        "inventories.yml",
        "playerkit.yml"
    };

    static final String[] LADDER_FILES = {
        "archer.yml",
        "axe.yml",
        "battlerush.yml",
        "bedwars.yml",
        "boxing.yml",
        "bridges.yml",
        "builduhc.yml",
        "cart.yml",
        "creeper.yml",
        "crystal.yml",
        "diamondpotion.yml",
        "fireball.yml",
        "gapple.yml",
        "mace.yml",
        "mlgrush.yml",
        "netheritepotion.yml",
        "pearlfight.yml",
        "sg.yml",
        "skywars.yml",
        "soup.yml",
        "spearelytra.yml",
        "spearmace.yml",
        "spleef.yml",
        "sumo.yml",
        "sword.yml",
        "tntsumo.yml"
    };

    public void saveResources(ZonePractice practice) {
        for (String fileName : ROOT_FILES) {
            InputStream resource = practice.getResource(fileName);
            if (resource == null) {
                Common.sendConsoleMMMessage("<red>Missing bundled resource: " + fileName);
                continue;
            }
            saveResource(practice, fileName, resource);
        }

        if (!new File(practice.getDataFolder(), "cosmetic-presets.yml").exists()) {
            practice.saveResource("cosmetic-presets.yml", false);
        }

        File ladderFolder = new File(practice.getDataFolder(), "ladders");
        if (!ladderFolder.exists()) {
            for (String fileName : LADDER_FILES) {
                practice.saveResource("ladders/" + fileName, false);
            }
        }
    }

    private void saveResource(ZonePractice practice, String fileName, InputStream resource) {
        byte[] bytes;
        YamlConfiguration bundled = new YamlConfiguration();
        try (InputStream in = resource) {
            bytes = in.readAllBytes();
            bundled.loadFromString(new String(bytes, StandardCharsets.UTF_8));
        } catch (IOException | InvalidConfigurationException e) {
            Common.sendConsoleMMMessage("<red>Couldn't read bundled " + fileName + ".");
            return;
        }

        String bundledVersion = bundled.getString("VERSION");
        if (bundledVersion == null) {
            Common.sendConsoleMMMessage("<red>Missing VERSION in bundled " + fileName + ".");
            return;
        }

        File document = new File(practice.getDataFolder(), fileName);
        YamlConfiguration before = document.exists() ? load(document) : null;
        int oldVersion = 0;
        if (before != null) {
            try {
                oldVersion =
                        Integer.parseInt(String.valueOf(before.get("VERSION")).trim());
            } catch (NumberFormatException ignored) {
            }
        }
        boolean updating = document.exists() && oldVersion != Integer.parseInt(bundledVersion.trim());

        String backupName = fileName.replace(".yml", "") + "-v" + oldVersion + ".yml";
        if (updating) {
            File backupDir = new File(practice.getDataFolder(), "backups");
            backupDir.mkdirs();
            try {
                Files.copy(
                        document.toPath(),
                        new File(backupDir, backupName).toPath(),
                        StandardCopyOption.REPLACE_EXISTING);
            } catch (IOException e) {
                Common.sendConsoleMMMessage("<red>Couldn't back up " + fileName + ", skipping its update.");
                return;
            }
        }

        try {
            update(document, bytes, fileName, bundledVersion);
        } catch (IOException e) {
            Common.sendConsoleMMMessage("<red>Couldn't load " + fileName + ".");
            return;
        }

        if (!updating) return;

        if (before == null) {
            Common.sendConsoleMMMessage(
                    "<green>Updated " + fileName + " to v" + bundledVersion + ". Backup: backups/" + backupName);
            return;
        }

        YamlConfiguration after = load(document);
        if (after == null) return;

        Set<String> beforeKeys = leafKeys(before, fileName);
        Set<String> afterKeys = leafKeys(after, fileName);
        Set<String> added = new TreeSet<>(afterKeys);
        added.removeAll(beforeKeys);
        Set<String> removed = new TreeSet<>(beforeKeys);
        removed.removeAll(afterKeys);

        Common.sendConsoleMMMessage("<green>Updated " + fileName + " v" + oldVersion + " -> v" + bundledVersion + ": "
                + added.size() + " added, " + removed.size() + " removed. Backup: backups/" + backupName);
        if (!removed.isEmpty()) {
            String list = removed.stream().limit(20).collect(Collectors.joining(", "));
            if (removed.size() > 20) list += " and " + (removed.size() - 20) + " more";
            Common.sendConsoleMMMessage("<gray>Removed from " + fileName + ": " + list);
        }
    }

    static void update(File document, byte[] bundled, String fileName, String bundledVersion) throws IOException {
        UpdaterSettings.Builder updater = UpdaterSettings.builder().setVersioning(new BasicVersioning("VERSION"));
        ConfigMigrations.apply(fileName, bundledVersion, updater);
        YamlDocument.create(
                document,
                new ByteArrayInputStream(bundled),
                GeneralSettings.DEFAULT,
                LoaderSettings.builder().setAutoUpdate(true).build(),
                DumperSettings.DEFAULT,
                updater.build());
    }

    private YamlConfiguration load(File file) {
        YamlConfiguration config = new YamlConfiguration();
        try {
            config.load(file);
            return config;
        } catch (IOException | InvalidConfigurationException e) {
            return null;
        }
    }

    static Set<String> leafKeys(YamlConfiguration config, String fileName) {
        Set<String> protectedRoutes = ConfigMigrations.getProtected(fileName);
        Set<String> keys = new TreeSet<>();
        for (String key : config.getKeys(true)) {
            if (key.equals("VERSION") || config.isConfigurationSection(key)) continue;
            boolean isProtected =
                    protectedRoutes.stream().anyMatch(route -> key.equals(route) || key.startsWith(route + "."));
            if (!isProtected) keys.add(key);
        }
        return keys;
    }
}
