package dev.nandi0813.practice.manager.ladder.enums;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.nandi0813.practice.manager.gui.setup.ladder.laddersettings.Settings.SettingType;
import dev.nandi0813.practice.testkit.PluginTestBase;
import java.util.Collections;
import org.junit.jupiter.api.Test;

final class LadderTypeSettingsTest extends PluginTestBase {

    @Test
    void windChargeCooldownIsOfferedWithTheOtherItemCooldowns() {
        assertTrue(LadderType.BASIC.getSettingTypes().contains(SettingType.WIND_CHARGE_COOLDOWN));
        for (LadderType type : LadderType.values())
            assertEquals(
                    Collections.frequency(type.getSettingTypes(), SettingType.ENDER_PEARL_COOLDOWN),
                    Collections.frequency(type.getSettingTypes(), SettingType.WIND_CHARGE_COOLDOWN),
                    type.name());
    }
}
