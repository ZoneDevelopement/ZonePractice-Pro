package dev.nandi0813.practice;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertFalse;

import dev.nandi0813.practice.testkit.PluginTestBase;
import org.junit.jupiter.api.Test;

final class PluginDisableTest extends PluginTestBase {

    @Test
    void disablesCleanlyWithPlayersOnline() {
        join("Erin");
        join("Frank");
        assertDoesNotThrow(() -> server.getPluginManager().disablePlugin(plugin));
        assertFalse(plugin.isEnabled());
    }
}
