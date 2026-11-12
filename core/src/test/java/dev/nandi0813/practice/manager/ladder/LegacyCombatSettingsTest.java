package dev.nandi0813.practice.manager.ladder;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.nandi0813.practice.manager.gui.setup.ladder.laddersettings.Settings.SettingType;
import dev.nandi0813.practice.manager.ladder.abstraction.normal.NormalLadder;
import dev.nandi0813.practice.manager.ladder.enums.LadderType;
import dev.nandi0813.practice.manager.ladder.enums.WeightClassType;
import dev.nandi0813.practice.testkit.Fixtures;
import dev.nandi0813.practice.testkit.PluginTestBase;
import org.junit.jupiter.api.Test;

final class LegacyCombatSettingsTest extends PluginTestBase {

    @Test
    void legacyOptionsDefaultOffAndPersist() {
        NormalLadder ladder = Fixtures.ladder("LegacyPersist", LadderType.BASIC, WeightClassType.UNRANKED);

        assertFalse(ladder.isLegacyPearlVelocity());
        assertFalse(ladder.isLegacyBlastProtection());

        ladder.setLegacyPearlVelocity(true);
        ladder.setLegacyBlastProtection(true);
        ladder.setData();
        ladder.getLadderFile().reloadFile();
        ladder.getData();

        assertTrue(ladder.isLegacyPearlVelocity());
        assertTrue(ladder.isLegacyBlastProtection());
        assertTrue(ladder.getLadderFile().getConfig().getBoolean("settings.legacypearlvelocity"));
        assertTrue(ladder.getLadderFile().getConfig().getBoolean("settings.legacyblastprotection"));
    }

    @Test
    void everyLadderTypeOffersLegacyOptions() {
        for (LadderType type : LadderType.values()) {
            assertTrue(type.getSettingTypes().contains(SettingType.LEGACY_PEARL_VELOCITY), type.name());
            assertTrue(type.getSettingTypes().contains(SettingType.LEGACY_BLAST_PROTECTION), type.name());
        }
    }
}
