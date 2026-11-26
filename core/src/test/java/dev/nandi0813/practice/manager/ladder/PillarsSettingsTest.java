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

final class PillarsSettingsTest extends PluginTestBase {

    @Test
    void pillarsStartMovementCannotBeDisabled() {
        NormalLadder ladder = Fixtures.ladder("PillarsMove", LadderType.PILLARS, WeightClassType.UNRANKED);

        assertTrue(ladder.isStartMove());
        ladder.setStartMove(false);
        assertTrue(ladder.isStartMove());

        ladder.getLadderFile().getConfig().set("settings.startmove", false);
        ladder.getData();
        assertTrue(ladder.isStartMove());

        ladder.setData();
        assertTrue(ladder.getLadderFile().getConfig().getBoolean("settings.startmove"));
        ladder.getLadderFile().reloadFile();
        ladder.getData();
        assertTrue(ladder.isStartMove());
        assertFalse(LadderType.PILLARS.getSettingTypes().contains(SettingType.START_MOVING));
    }

    @Test
    void basicStartMovementRemainsConfigurable() {
        NormalLadder ladder = Fixtures.ladder("BasicMove", LadderType.BASIC, WeightClassType.UNRANKED);

        assertTrue(LadderType.BASIC.getSettingTypes().contains(SettingType.START_MOVING));
        ladder.setStartMove(false);
        assertFalse(ladder.isStartMove());

        ladder.setData();
        ladder.getLadderFile().reloadFile();
        ladder.getData();
        assertFalse(ladder.isStartMove());
    }
}
