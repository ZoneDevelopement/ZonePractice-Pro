package dev.nandi0813.practice.manager.ladder;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.nandi0813.practice.manager.duel.DuelSettings;
import dev.nandi0813.practice.manager.gui.setup.ladder.laddersettings.Settings.SettingType;
import dev.nandi0813.practice.manager.ladder.abstraction.normal.NormalLadder;
import dev.nandi0813.practice.manager.ladder.enums.LadderType;
import dev.nandi0813.practice.manager.ladder.enums.WeightClassType;
import dev.nandi0813.practice.testkit.Fixtures;
import dev.nandi0813.practice.testkit.PluginTestBase;
import java.util.Collections;
import java.util.Set;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

final class LadderCraftingTest extends PluginTestBase {

    @Test
    void defaultsMatchTheLadderType() {
        Set<LadderType> on = Set.of(LadderType.BUILD, LadderType.SKYWARS, LadderType.PILLARS);
        for (LadderType type : LadderType.values()) {
            NormalLadder ladder = Fixtures.ladder("CraftDef" + type, type, WeightClassType.UNRANKED);
            assertEquals(on.contains(type), ladder.isCrafting(), type.name());
            assertTrue(Collections.frequency(type.getSettingTypes(), SettingType.CRAFTING) <= 1, type.name());
        }
        assertTrue(LadderType.RANDOMIZER.getSettingTypes().contains(SettingType.CRAFTING));
        assertTrue(LadderType.PILLARS.getSettingTypes().contains(SettingType.CRAFTING));
    }

    @Test
    void toggleIsSavedAndUsedByMatches() {
        NormalLadder ladder = Fixtures.ladder("CraftRandom", LadderType.RANDOMIZER, WeightClassType.UNRANKED);
        ladder.setCrafting(true);
        ladder.setData();
        ladder.setCrafting(false);
        ladder.getLadderFile().reloadFile();
        ladder.getData();

        assertTrue(ladder.isCrafting());
        assertTrue(DuelSettings.empty().resolveCrafting(ladder));
        DuelSettings override = DuelSettings.empty();
        override.setCrafting(false);
        assertFalse(override.resolveCrafting(ladder));
    }

    @Test
    void oldPillarsKeyIsStillRead() {
        NormalLadder ladder = Fixtures.ladder("CraftPillars", LadderType.PILLARS, WeightClassType.UNRANKED);
        YamlConfiguration config = ladder.getLadderFile().getConfig();
        config.set("settings.crafting", null);
        config.set("settings.pillars.crafting", false);
        ladder.getData();
        assertFalse(ladder.isCrafting());

        ladder.setCrafting(true);
        ladder.setData();
        ladder.getData();
        assertTrue(ladder.isCrafting());
    }
}
