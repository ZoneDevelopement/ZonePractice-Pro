package dev.nandi0813.practice.util.placeholderapi;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.nandi0813.practice.manager.backend.ConfigManager;
import dev.nandi0813.practice.testkit.PluginTestBase;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

final class PlayerExpansionDisabledModeTest extends PluginTestBase {

    @AfterEach
    void reset() {
        ConfigManager.getConfig().set("QUEUE.RANKED.ENABLED", true);
        ConfigManager.getConfig().set("QUEUE.UNRANKED.ENABLED", true);
    }

    @Test
    void rankedOffBlocksEloPlaceholdersOnly() {
        assertFalse(PlayerExpansion.isDisabledModePlaceholder("elo_global"));

        ConfigManager.getConfig().set("QUEUE.RANKED.ENABLED", false);
        assertTrue(PlayerExpansion.isDisabledModePlaceholder("elo_global"));
        assertTrue(PlayerExpansion.isDisabledModePlaceholder("lb_global_elo_1_k"));
        assertFalse(PlayerExpansion.isDisabledModePlaceholder("lb_global_wins_1_k"));
        assertFalse(PlayerExpansion.isDisabledModePlaceholder("wins_unranked"));
    }
}
