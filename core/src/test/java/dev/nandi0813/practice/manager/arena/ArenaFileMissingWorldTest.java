package dev.nandi0813.practice.manager.arena;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.nandi0813.practice.manager.arena.arenas.Arena;
import dev.nandi0813.practice.testkit.PluginTestBase;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

final class ArenaFileMissingWorldTest extends PluginTestBase {

    private static final String LOST_ARENA = """
            name: lost
            type: BASIC
            enabled: true
            corner:
              1:
                ==: org.bukkit.Location
                world: notloaded
                x: 0.0
                y: 64.0
                z: 0.0
                pitch: 0.0
                yaw: 0.0
            """;

    private static Path arenaFile(String name) {
        return plugin.getDataFolder().toPath().resolve("arenas").resolve(name + ".yml");
    }

    @Test
    void arenaWithUnloadedWorldKeepsItsFileAndStaysDisabled() throws Exception {
        Path file = arenaFile("lost");
        Files.createDirectories(file.getParent());
        Files.writeString(file, LOST_ARENA, StandardCharsets.UTF_8);

        Arena arena = new Arena("lost", ArenaType.BASIC);
        assertEquals(LOST_ARENA, Files.readString(file, StandardCharsets.UTF_8), "file untouched on load");
        assertTrue(arena.isDataLocked(), "arena locked while its world is missing");
        assertFalse(arena.isEnabled(), "locked arena is disabled");

        arena.setData();
        assertEquals(LOST_ARENA, Files.readString(file, StandardCharsets.UTF_8), "file untouched on save");
    }

    @Test
    void newArenaWithoutFileCreatesItAndIsNotLocked() {
        Path file = arenaFile("freshnew");
        assertFalse(Files.exists(file), "no file before the arena is created");

        Arena arena = new Arena("freshnew", ArenaType.BASIC);
        assertTrue(Files.exists(file), "file created for a new arena");
        assertFalse(arena.isDataLocked(), "new arena is not locked");
    }
}
