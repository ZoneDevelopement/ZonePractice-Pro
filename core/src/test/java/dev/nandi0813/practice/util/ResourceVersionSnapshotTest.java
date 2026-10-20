package dev.nandi0813.practice.util;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Stream;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.TestFactory;

final class ResourceVersionSnapshotTest {

    @TestFactory
    Stream<DynamicTest> versionBumpedWhenKeysChange() {
        return Arrays.stream(SaveResource.ROOT_FILES)
                .map(file -> DynamicTest.dynamicTest(file, () -> {
                    YamlConfiguration config = TestResources.load(file);
                    int version = Integer.parseInt(config.getString("VERSION").trim());
                    Set<String> keys = SaveResource.leafKeys(config, file);
                    Path snapshot = TestResources.SNAPSHOTS.resolve(file.replace(".yml", ".keys"));

                    if (Boolean.getBoolean("zpp.updateSnapshots")) {
                        Files.createDirectories(snapshot.getParent());
                        List<String> lines = new ArrayList<>();
                        lines.add("VERSION: " + version);
                        lines.addAll(keys);
                        Files.write(snapshot, lines, StandardCharsets.UTF_8);
                        return;
                    }

                    assertTrue(
                            Files.exists(snapshot), file + ": no snapshot. Run ./gradlew :core:test -PupdateSnapshots");
                    List<String> lines = Files.readAllLines(snapshot, StandardCharsets.UTF_8);
                    int snapshotVersion = Integer.parseInt(
                            lines.getFirst().substring("VERSION: ".length()).trim());
                    Set<String> snapshotKeys = new TreeSet<>(lines.subList(1, lines.size()));
                    if (snapshotVersion == version && snapshotKeys.equals(keys)) return;

                    Set<String> added = new TreeSet<>(keys);
                    added.removeAll(snapshotKeys);
                    Set<String> removed = new TreeSet<>(snapshotKeys);
                    removed.removeAll(keys);
                    if (snapshotVersion == version)
                        fail(file + ": keys changed but VERSION is still " + version
                                + ". Bump VERSION (add ConfigMigrations.rename/remove for renamed or removed keys), then run"
                                + " ./gradlew :core:test -PupdateSnapshots. Added: " + added + " Removed: " + removed);
                    fail(file + ": VERSION changed " + snapshotVersion + " -> " + version
                            + ". Run ./gradlew :core:test -PupdateSnapshots to accept it. Added: " + added
                            + " Removed: "
                            + removed);
                }));
    }
}
