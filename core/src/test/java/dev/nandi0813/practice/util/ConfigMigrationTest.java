package dev.nandi0813.practice.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.io.File;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Stream;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestFactory;
import org.junit.jupiter.api.io.TempDir;

final class ConfigMigrationTest {

    @TempDir
    Path tempDir;

    @TestFactory
    Stream<DynamicTest> updateKeepsUserValuesAndAddsMissingKeys() {
        return Arrays.stream(SaveResource.ROOT_FILES)
                .map(file -> DynamicTest.dynamicTest(file, () -> {
                    byte[] bundledBytes = TestResources.bytes(file);
                    YamlConfiguration bundled = TestResources.load(file);
                    String version = bundled.getString("VERSION").trim();
                    List<String> leaves = new ArrayList<>(SaveResource.leafKeys(bundled, file));
                    String removedKey = leaves.isEmpty() ? null : leaves.getFirst();
                    String userKey = leaves.stream()
                            .filter(k -> !k.equals(removedKey)
                                    && (bundled.get(k) instanceof String || bundled.get(k) instanceof Boolean))
                            .findFirst()
                            .orElse(null);
                    Object userValue = null;
                    if (userKey != null) {
                        userValue = bundled.get(userKey) instanceof Boolean b ? !b : "zpp-test-user-value";
                    }

                    YamlConfiguration user = TestResources.load(file);
                    if (removedKey != null) user.set(removedKey, null);
                    if (userKey != null) user.set(userKey, userValue);
                    user.set("VERSION", Integer.parseInt(version) - 1);
                    String protectedRoute = ConfigMigrations.getProtected(file).stream()
                            .sorted()
                            .filter(user::isConfigurationSection)
                            .findFirst()
                            .orElse(null);
                    if (protectedRoute != null) user.set(protectedRoute + ".ZPP-TEST-ENTRY", "zpp-test-protected");

                    File document = tempDir.resolve(file).toFile();
                    user.save(document);
                    SaveResource.update(document, bundledBytes, file, version);

                    YamlConfiguration after = new YamlConfiguration();
                    after.load(document);
                    assertEquals(
                            Integer.parseInt(version),
                            Integer.parseInt(after.getString("VERSION").trim()),
                            "VERSION");
                    if (removedKey != null) {
                        assertEquals(
                                bundled.get(removedKey),
                                after.get(removedKey),
                                "missing key " + removedKey + " restored");
                    }
                    if (userKey != null) {
                        assertEquals(userValue, after.get(userKey), "user value of " + userKey + " kept");
                    }
                    if (protectedRoute != null) {
                        assertEquals(
                                "zpp-test-protected",
                                after.getString(protectedRoute + ".ZPP-TEST-ENTRY"),
                                "protected section " + protectedRoute + " kept");
                    }
                }));
    }

    @Test
    void enderpearlCooldownMovedOutOfMapScan() throws Exception {
        YamlConfiguration user = TestResources.load("language.yml");
        user.set("EVENT.ENDERPEARL-COOLDOWN", null);
        user.set("EVENT.MAP-SCAN.ENDERPEARL-COOLDOWN", "zpp-custom");
        user.set("VERSION", 65);
        File document = tempDir.resolve("language.yml").toFile();
        user.save(document);

        SaveResource.update(
                document,
                TestResources.bytes("language.yml"),
                "language.yml",
                TestResources.load("language.yml").getString("VERSION").trim());

        YamlConfiguration after = new YamlConfiguration();
        after.load(document);
        assertEquals("zpp-custom", after.getString("EVENT.ENDERPEARL-COOLDOWN"));
        assertFalse(after.contains("EVENT.MAP-SCAN.ENDERPEARL-COOLDOWN"));
    }

    @Test
    void actionBarMatchMovedToDuelKey() throws Exception {
        YamlConfiguration user = TestResources.load("language.yml");
        for (String type : List.of("DUEL", "PARTY_FFA", "PARTY_SPLIT", "PARTY_VS_PARTY", "BOT")) {
            user.set("ACTION-BAR.MATCH-" + type, null);
        }
        user.set("ACTION-BAR.MATCH", "zpp-custom");
        user.set("VERSION", 83);
        File document = tempDir.resolve("language.yml").toFile();
        user.save(document);

        SaveResource.update(
                document,
                TestResources.bytes("language.yml"),
                "language.yml",
                TestResources.load("language.yml").getString("VERSION").trim());

        YamlConfiguration after = new YamlConfiguration();
        after.load(document);
        assertEquals("zpp-custom", after.getString("ACTION-BAR.MATCH-DUEL"));
        assertFalse(after.contains("ACTION-BAR.MATCH"));
    }

    @Test
    void pillarsCraftingItemMovedToSharedKey() throws Exception {
        String settings = "GUIS.SETUP.LADDER.SETTINGS.";
        YamlConfiguration user = TestResources.load("guis.yml");
        user.set(settings + "ICONS.CRAFTING", null);
        user.set(settings + "SETTING-NAMES.CRAFTING", null);
        user.set(settings + "ICONS.PILLARS-CRAFTING.ENABLED.NAME", "zpp-custom");
        user.set(settings + "SETTING-NAMES.PILLARS_CRAFTING", "zpp-custom");
        user.set("VERSION", 96);
        File document = tempDir.resolve("guis.yml").toFile();
        user.save(document);

        SaveResource.update(
                document,
                TestResources.bytes("guis.yml"),
                "guis.yml",
                TestResources.load("guis.yml").getString("VERSION").trim());

        YamlConfiguration after = new YamlConfiguration();
        after.load(document);
        assertEquals("zpp-custom", after.getString(settings + "ICONS.CRAFTING.ENABLED.NAME"));
        assertEquals("zpp-custom", after.getString(settings + "SETTING-NAMES.CRAFTING"));
        assertFalse(after.contains(settings + "ICONS.PILLARS-CRAFTING"));
    }

    @Test
    void effectEditorMovedOutOfLadderSetup() throws Exception {
        YamlConfiguration user = TestResources.load("guis.yml");
        user.set("GUIS.EFFECT-EDITOR", null);
        user.set("GUIS.SETUP.LADDER.EFFECTS.TITLE", "<dark_blue>%ladder% <dark_gray>- Effects");
        user.set("VERSION", 85);
        File document = tempDir.resolve("guis.yml").toFile();
        user.save(document);

        SaveResource.update(
                document,
                TestResources.bytes("guis.yml"),
                "guis.yml",
                TestResources.load("guis.yml").getString("VERSION").trim());

        YamlConfiguration after = new YamlConfiguration();
        after.load(document);
        assertEquals(
                TestResources.load("guis.yml").getString("GUIS.EFFECT-EDITOR.TITLE"),
                after.getString("GUIS.EFFECT-EDITOR.TITLE"));
        assertFalse(after.contains("GUIS.SETUP.LADDER.EFFECTS"));
    }
}
