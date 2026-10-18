package dev.nandi0813.practice.util;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

final class ResourceKeysTest {

    private static String source;

    private static final Pattern SEND_LANG =
            Pattern.compile("\\bCommon\\.sendLang\\(\\s*\\w+\\s*,\\s*\"([^\"]+)\"\\s*[,)]");

    // Read with a code default or as a legacy fallback.
    private static final Map<String, Set<String>> ALLOWED_MISSING = Map.of(
            "config.yml",
            Set.of(
                    "MYSQL-DATABASE.CONNECTION.POOL-SIZE",
                    "QUEUE.UNRANKED.CUSTOM-KIT-QUEUE-ENABLED",
                    "RANKED.LIMIT.ENABLED"));

    @BeforeAll
    static void readSource() throws IOException {
        StringBuilder builder = new StringBuilder();
        try (Stream<Path> files = Files.walk(TestResources.MAIN_JAVA)) {
            for (Path p : files.filter(Files::isRegularFile)
                    .filter(f -> f.toString().endsWith(".java"))
                    .sorted()
                    .toList()) {
                builder.append(Files.readString(p, StandardCharsets.UTF_8)).append('\n');
            }
        }
        source = builder.toString();
    }

    private static Pattern call(String cls) {
        return Pattern.compile("\\b" + cls + "\\.\\w+\\(\\s*\"([^\"]+)\"\\s*[,)]");
    }

    private static void assertKeysExist(String file, boolean upperCase, Pattern... patterns) throws Exception {
        Set<String> used = new TreeSet<>();
        for (Pattern pattern : patterns) {
            Matcher matcher = pattern.matcher(source);
            while (matcher.find()) {
                String key = matcher.group(1);
                used.add(upperCase ? key.toUpperCase(Locale.ROOT) : key);
            }
        }
        assertTrue(used.size() > 100, file + ": pattern matched only " + used.size() + " keys");

        YamlConfiguration yml = TestResources.load(file);
        Set<String> allowed = ALLOWED_MISSING.getOrDefault(file, Set.of());
        Set<String> missing = new TreeSet<>();
        for (String key : used) {
            if (!yml.contains(key) && !allowed.contains(key)) missing.add(key);
        }
        assertTrue(missing.isEmpty(), file + " is missing keys used in code: " + missing);
    }

    @Test
    void languageKeysExist() throws Exception {
        assertKeysExist("language.yml", true, call("LanguageManager"), SEND_LANG);
    }

    @Test
    void configKeysExist() throws Exception {
        assertKeysExist("config.yml", false, call("ConfigManager"));
    }

    @Test
    void guiKeysExist() throws Exception {
        assertKeysExist("guis.yml", true, call("GUIFile"));
    }
}
