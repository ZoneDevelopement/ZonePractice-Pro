package dev.nandi0813.practice.manager.gui.setup.ladder.laddersettings.Settings.Items;

import dev.nandi0813.practice.manager.backend.GUIFile;
import dev.nandi0813.practice.manager.gui.GUIType;
import dev.nandi0813.practice.manager.gui.setup.ladder.LadderSetupManager;
import dev.nandi0813.practice.manager.gui.setup.ladder.laddersettings.Settings.SettingItem;
import dev.nandi0813.practice.manager.gui.setup.ladder.laddersettings.Settings.SettingType;
import dev.nandi0813.practice.manager.gui.setup.ladder.laddersettings.Settings.SettingsGui;
import dev.nandi0813.practice.manager.ladder.abstraction.normal.NormalLadder;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;

/** Opens another setup menu of the ladder. */
public class LinkSettingItem extends SettingItem {

    private final String iconKey;
    private final GUIType target;

    public LinkSettingItem(
            SettingsGui settingsGui, NormalLadder ladder, SettingType settingType, String iconKey, GUIType target) {
        super(settingsGui, settingType, ladder);
        this.iconKey = iconKey;
        this.target = target;
    }

    @Override
    public void updateItemStack() {
        this.guiItem = GUIFile.getGuiItem("GUIS.SETUP.LADDER.SETTINGS.ICONS." + iconKey);
    }

    @Override
    public void clickEvent(InventoryClickEvent e) {
        LadderSetupManager.open(ladder, target, (Player) e.getWhoClicked());
    }
}
