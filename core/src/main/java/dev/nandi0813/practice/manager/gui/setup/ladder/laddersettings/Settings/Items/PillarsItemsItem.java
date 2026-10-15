package dev.nandi0813.practice.manager.gui.setup.ladder.laddersettings.Settings.Items;

import dev.nandi0813.practice.manager.backend.GUIFile;
import dev.nandi0813.practice.manager.gui.GUIType;
import dev.nandi0813.practice.manager.gui.setup.ladder.LadderSetupManager;
import dev.nandi0813.practice.manager.gui.setup.ladder.laddersettings.Settings.SettingItem;
import dev.nandi0813.practice.manager.gui.setup.ladder.laddersettings.Settings.SettingType;
import dev.nandi0813.practice.manager.gui.setup.ladder.laddersettings.Settings.SettingsGui;
import dev.nandi0813.practice.manager.ladder.type.Pillars;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;

public class PillarsItemsItem extends SettingItem {

    private final Pillars pillars;

    public PillarsItemsItem(SettingsGui settingsGui, Pillars pillars) {
        super(settingsGui, SettingType.PILLARS_ITEMS, pillars);
        this.pillars = pillars;
    }

    @Override
    public void updateItemStack() {
        this.guiItem = GUIFile.getGuiItem("GUIS.SETUP.LADDER.SETTINGS.ICONS.PILLARS-ITEMS");
    }

    @Override
    public void clickEvent(InventoryClickEvent e) {
        LadderSetupManager.open(pillars, GUIType.Ladder_PillarsItems, (Player) e.getWhoClicked());
    }
}
