package dev.nandi0813.practice.manager.division;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.nandi0813.practice.manager.backend.ConfigManager;
import dev.nandi0813.practice.manager.leaderboard.hologram.HologramManager;
import dev.nandi0813.practice.manager.leaderboard.types.LbSecondaryType;
import dev.nandi0813.practice.testkit.PluginTestBase;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

final class DivisionRankedOffTest extends PluginTestBase {

    private static final String RANKED = "QUEUE.RANKED.ENABLED";

    @AfterEach
    void resetConfig() {
        ConfigManager.getConfig().set(RANKED, true);
    }

    @Test
    void divisionsCountByWinsWhenRankedIsOff() {
        DivisionManager divisions = DivisionManager.getInstance();

        // default divisions.yml: REQUIRE.ELO true
        assertTrue(divisions.isCOUNT_BY_ELO());

        ConfigManager.getConfig().set(RANKED, false);
        assertFalse(divisions.isCOUNT_BY_ELO());
        assertTrue(divisions.isCOUNT_BY_WINS());
    }

    @Test
    void rankedRelatedHologramTypesHiddenWhenRankedIsOff() {
        assertTrue(HologramManager.getInstance().getLbSecondaryTypes().contains(LbSecondaryType.ELO));

        ConfigManager.getConfig().set(RANKED, false);
        for (LbSecondaryType type : HologramManager.getInstance().getLbSecondaryTypes()) {
            assertFalse(type.isRankedRelated(), type.name());
        }
    }
}
