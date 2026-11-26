package dev.nandi0813.practice.util;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;
import org.bukkit.configuration.file.YamlConfiguration;

final class TestResources {

    static final Path MAIN_RESOURCES = Path.of("src/main/resources");
    static final Path MAIN_JAVA = Path.of("src/main/java");
    static final Path SNAPSHOTS = Path.of("src/test/resources/snapshots");

    private TestResources() {}

    static byte[] bytes(String path) throws IOException {
        return Files.readAllBytes(MAIN_RESOURCES.resolve(path));
    }

    static YamlConfiguration load(String path) throws Exception {
        YamlConfiguration config = new YamlConfiguration();
        config.loadFromString(new String(bytes(path), StandardCharsets.UTF_8));
        return config;
    }

    static List<Path> ymlFiles() throws IOException {
        try (Stream<Path> files = Files.walk(MAIN_RESOURCES)) {
            return files.filter(Files::isRegularFile)
                    .filter(p -> p.getFileName().toString().endsWith(".yml"))
                    .sorted()
                    .toList();
        }
    }
}
