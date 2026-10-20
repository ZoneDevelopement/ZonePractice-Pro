package dev.nandi0813.practice.manager.fight.match.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.nandi0813.practice.manager.backend.ConfigManager;
import dev.nandi0813.practice.util.Pair;
import java.io.File;
import java.lang.reflect.Field;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

final class EloChangeTest {

    private YamlConfiguration config;

    @BeforeEach
    void setUp() throws Exception {
        config = new YamlConfiguration();
        config.load(new File("src/main/resources/config.yml"));

        Field f = ConfigManager.class.getDeclaredField("config");
        f.setAccessible(true);
        f.set(null, config);
    }

    private void configure(String mode, int kFactor, int maxChange) {
        config.set("QUEUE.RANKED.ELO-SYSTEM.MODE", mode);
        config.set("QUEUE.RANKED.ELO-SYSTEM.K-FACTOR", kFactor);
        config.set("QUEUE.RANKED.ELO-SYSTEM.MAX-CHANGE", maxChange);
        EloMode.validateConfig();
    }

    private void assertChange(int winnerElo, int loserElo, int expectedWinner, int expectedLoser) {
        Pair<Integer, Integer> c = MatchUtil.getEloChange(winnerElo, loserElo);
        assertEquals(expectedWinner, c.getFirst());
        assertEquals(expectedLoser, c.getSecond());
    }

    @Test
    void equalRatingsSplitHalfTheKFactor() {
        configure("SKILL", 32, 0);
        assertChange(1000, 1000, 16, -16);
    }

    @Test
    void favouriteWinGainsLittle() {
        configure("SKILL", 32, 0);
        assertChange(1400, 1000, 3, -3);
    }

    @Test
    void upsetWinGainsMuch() {
        configure("SKILL", 32, 0);
        assertChange(1000, 1400, 29, -29);
    }

    @Test
    void kFactorBelowOneIsRaisedToOne() {
        configure("SKILL", 0, 0);
        assertChange(1000, 1400, 1, -1);
    }

    @Test
    void maxChangeClampsBothPlayers() {
        configure("SKILL", 64, 10);
        assertChange(1000, 1400, 10, -10);
    }

    @Test
    void randomModeIsSymmetricAndInRange() {
        configure("RANDOM", 32, 0);
        config.set("QUEUE.RANKED.ELO-CHANGE", "10-20");
        for (int i = 0; i < 200; i++) {
            Pair<Integer, Integer> c = MatchUtil.getEloChange(1000, 1000);
            assertTrue(c.getFirst() >= 10 && c.getFirst() <= 19, "got " + c.getFirst());
            assertEquals(-c.getFirst(), c.getSecond());
        }
    }
}
