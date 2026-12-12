package dev.nandi0813.practice.manager.leaderboard.hologram;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.nandi0813.practice.manager.backend.BackendManager;
import dev.nandi0813.practice.manager.backend.ConfigManager;
import dev.nandi0813.practice.manager.leaderboard.hologram.holograms.GlobalHologram;
import dev.nandi0813.practice.testkit.PluginTestBase;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

final class HologramRankedToggleTest extends PluginTestBase {

    private static final String RANKED = "QUEUE.RANKED.ENABLED";
    private static final String PATH = "holograms.rankedToggleTest";

    @AfterEach
    void reset() {
        ConfigManager.getConfig().set(RANKED, true);
        BackendManager.getConfig().set(PATH, null);
    }

    @Test
    void eloHologramStaysEnabledAndSavedWhileRankedIsOff() {
        YamlConfiguration config = BackendManager.getConfig();
        config.set(PATH + ".enabled", true);
        config.set(PATH + ".type", HologramType.GLOBAL.name());
        config.set(PATH + ".lb-type", "ELO");

        ConfigManager.getConfig().set(RANKED, false);
        GlobalHologram hologram = new GlobalHologram("rankedToggleTest");

        assertTrue(hologram.isEnabled());
        assertFalse(hologram.typeAllowed());

        hologram.setData();
        assertTrue(config.getBoolean(PATH + ".enabled"));

        ConfigManager.getConfig().set(RANKED, true);
        assertTrue(hologram.typeAllowed());
    }
}
