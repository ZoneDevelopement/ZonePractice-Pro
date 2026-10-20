package dev.nandi0813.practice.util;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.TreeSet;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

final class ResourceFilesTest {

    private static final Pattern LEGACY = Pattern.compile("[&§][0-9a-fk-orA-FK-OR]|&#[0-9a-fA-F]{6}");

    @Test
    void allYmlFilesParse() throws Exception {
        List<String> failures = new ArrayList<>();
        for (Path p : TestResources.ymlFiles()) {
            try {
                new YamlConfiguration().loadFromString(Files.readString(p, StandardCharsets.UTF_8));
            } catch (Exception e) {
                failures.add(p + ": " + e.getMessage());
            }
        }
        assertTrue(failures.isEmpty(), String.join("\n", failures));
    }

    @Test
    void rootFilesHaveIntegerVersion() throws Exception {
        for (String f : SaveResource.ROOT_FILES) {
            String v = TestResources.load(f).getString("VERSION");
            assertNotNull(v, f);
            assertDoesNotThrow(() -> Integer.parseInt(v.trim()), f);
        }
    }

    @Test
    void bundledFilesExist() {
        for (String name : SaveResource.ROOT_FILES) {
            assertTrue(Files.isRegularFile(TestResources.MAIN_RESOURCES.resolve(name)), name);
        }
        assertTrue(
                Files.isRegularFile(TestResources.MAIN_RESOURCES.resolve("cosmetic-presets.yml")),
                "cosmetic-presets.yml");
    }

    @Test
    void noLegacyColorCodes() throws Exception {
        List<String> hits = new ArrayList<>();
        for (Path p : TestResources.ymlFiles()) {
            YamlConfiguration config = new YamlConfiguration();
            config.loadFromString(Files.readString(p, StandardCharsets.UTF_8));
            for (String key : config.getKeys(true)) {
                Object value = config.get(key);
                List<Object> values = new ArrayList<>();
                if (value instanceof List<?> list) values.addAll(list);
                else values.add(value);
                for (Object item : values) {
                    if (item instanceof String s && LEGACY.matcher(s).find()) {
                        hits.add(TestResources.MAIN_RESOURCES.relativize(p) + ": " + key + " = " + s);
                    }
                }
            }
        }
        assertTrue(hits.isEmpty(), String.join("\n", hits));
    }

    @Test
    void ladderFilesMatchSaveResource() throws Exception {
        TreeSet<String> onDisk = new TreeSet<>();
        try (Stream<Path> files = Files.list(TestResources.MAIN_RESOURCES.resolve("ladders"))) {
            files.map(p -> p.getFileName().toString())
                    .filter(name -> name.endsWith(".yml"))
                    .forEach(onDisk::add);
        }
        assertEquals(new TreeSet<>(List.of(SaveResource.LADDER_FILES)), onDisk);
    }
}
