package dev.nandi0813.practice;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.nandi0813.practice.testkit.PluginTestBase;
import java.util.List;
import org.bukkit.command.PluginCommand;
import org.junit.jupiter.api.Test;

final class PluginBootTest extends PluginTestBase {

    @Test
    void pluginIsFullyLoaded() {
        assertTrue(plugin.isEnabled());
        assertTrue(ZonePractice.isFullyLoaded());
        assertTrue(
                plugin.getStartUpProgress().values().stream().allMatch(Boolean::booleanValue),
                plugin.getStartUpProgress().toString());
    }

    @Test
    void coreCommandsHaveExecutors() {
        for (String name :
                List.of("practice", "duel", "party", "queue", "ranked", "unranked", "spectate", "staff", "settings")) {
            PluginCommand cmd = server.getPluginCommand(name);
            assertNotNull(cmd, name);
            assertNotSame(plugin, cmd.getExecutor(), name + " has no executor");
        }
    }
}
