package dev.nandi0813.practice.manager.gui.setup.ladder.laddersettings.Settings.Items;

import dev.nandi0813.practice.manager.backend.GUIFile;
import dev.nandi0813.practice.manager.gui.GUIType;
import dev.nandi0813.practice.manager.gui.setup.ladder.LadderSetupManager;
import dev.nandi0813.practice.manager.gui.setup.ladder.laddersettings.Settings.SettingItem;
import dev.nandi0813.practice.manager.gui.setup.ladder.laddersettings.Settings.SettingType;
import dev.nandi0813.practice.manager.gui.setup.ladder.laddersettings.Settings.SettingsGui;
import dev.nandi0813.practice.manager.ladder.type.Randomizer;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;

public class RandomizerPoolItem extends SettingItem {

    private final Randomizer randomizer;

    public RandomizerPoolItem(SettingsGui settingsGui, Randomizer randomizer) {
        super(settingsGui, SettingType.RANDOMIZER_POOL, randomizer);
        this.randomizer = randomizer;
    }

    @Override
    public void updateItemStack() {
        this.guiItem = GUIFile.getGuiItem("GUIS.SETUP.LADDER.SETTINGS.ICONS.RANDOMIZER-POOL");
    }

    @Override
    public void clickEvent(InventoryClickEvent e) {
        LadderSetupManager.update(randomizer, GUIType.Ladder_RandomizerPool);
        LadderSetupManager.open(randomizer, GUIType.Ladder_RandomizerPool, (Player) e.getWhoClicked());
    }
}
