package dev.nandi0813.practice.manager.backend;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.nandi0813.practice.testkit.PluginTestBase;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

final class ConfigFileTest extends PluginTestBase {

    private static final String SAMPLE = """
            # header line

            name: Sample
            # a comment
            stats:
              wins: 3 # inline
              kits:
              - one
              - two
            empty: {}
            """;

    private static final class SampleFile extends ConfigFile {

        SampleFile() {
            super("/config-file-test/", "sample");
        }

        @Override
        public void setData() {}

        @Override
        public void getData() {}
    }

    // Reads BaseConstructor.constructedObjects of the config's private YamlConstructor.
    private static int cachedNodes(YamlConfiguration config) throws ReflectiveOperationException {
        Field constructorField = YamlConfiguration.class.getDeclaredField("constructor");
        constructorField.setAccessible(true);
        Object constructor = constructorField.get(config);
        Field cache = org.yaml.snakeyaml.constructor.BaseConstructor.class.getDeclaredField("constructedObjects");
        cache.setAccessible(true);
        return ((Map<?, ?>) cache.get(constructor)).size();
    }

    private static Path sampleFile() {
        return plugin.getDataFolder().toPath().resolve("config-file-test/sample.yml");
    }

    @BeforeEach
    void writeSampleFile() throws Exception {
        Files.createDirectories(sampleFile().getParent());
        Files.writeString(sampleFile(), SAMPLE);
    }

    @Test
    void loadKeepsValuesWithoutParseCache() throws Exception {
        SampleFile file = new SampleFile();
        assertEquals("Sample", file.getString("name"));
        assertEquals(3, file.getInt("stats.wins"));
        assertEquals(List.of("one", "two"), file.getConfig().getStringList("stats.kits"));
        assertTrue(file.getConfig().isConfigurationSection("empty"));
        assertEquals(0, cachedNodes(file.getConfig()));
        file.reloadFile();
        file.reloadFile();
        assertEquals(3, file.getInt("stats.wins"));
        assertEquals(0, cachedNodes(file.getConfig()));
    }

    @Test
    void saveKeepsComments() throws Exception {
        SampleFile file = new SampleFile();
        file.getConfig().set("stats.wins", 4);
        file.saveFile();
        String saved = Files.readString(sampleFile());
        assertTrue(saved.contains("# header line"), saved);
        assertTrue(saved.contains("# a comment"), saved);
        assertTrue(saved.contains("# inline"), saved);
        assertTrue(saved.contains("wins: 4"), saved);
    }

    @Test
    void reloadDropsRemovedKeys() throws Exception {
        SampleFile file = new SampleFile();
        Files.writeString(sampleFile(), "name: Other\n");
        file.reloadFile();
        assertEquals("Other", file.getString("name"));
        assertFalse(file.getConfig().contains("stats"));
    }
}
