package dev.nandi0813.practice.manager.gui.setup.ladder.laddersettings.Settings.Items;

import dev.nandi0813.practice.manager.backend.GUIFile;
import dev.nandi0813.practice.manager.fight.border.BorderSettings;
import dev.nandi0813.practice.manager.gui.GUI;
import dev.nandi0813.practice.manager.gui.GUIType;
import dev.nandi0813.practice.manager.gui.setup.ladder.LadderSetupManager;
import dev.nandi0813.practice.manager.gui.setup.ladder.laddersettings.ShrinkingBorderGui;
import dev.nandi0813.practice.manager.gui.setup.ladder.laddersettings.Settings.SettingItem;
import dev.nandi0813.practice.manager.gui.setup.ladder.laddersettings.Settings.SettingType;
import dev.nandi0813.practice.manager.gui.setup.ladder.laddersettings.Settings.SettingsGui;
import dev.nandi0813.practice.manager.ladder.abstraction.normal.NormalLadder;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;

public class ShrinkingBorderItem extends SettingItem {

    public ShrinkingBorderItem(SettingsGui settingsGui, NormalLadder ladder) {
        super(settingsGui, SettingType.SHRINKING_BORDER, ladder);
    }

    @Override
    public void updateItemStack() {
        BorderSettings border = ladder.getBorderSettings();
        String path = "GUIS.SETUP.LADDER.SETTINGS.ICONS.SHRINKING-BORDER."
                + (border.isEnabled() ? "ENABLED" : "DISABLED");
        this.guiItem = ShrinkingBorderGui.replaceValues(GUIFile.getGuiItem(path), border);
    }

    @Override
    public boolean isViewableWhileEnabled() {
        return true;
    }

    @Override
    public void clickEvent(InventoryClickEvent e) {
        GUI gui = LadderSetupManager.getInstance()
                .getLadderSetupGUIs()
                .get(ladder)
                .get(GUIType.Ladder_ShrinkingBorder);
        if (gui != null) gui.open((Player) e.getWhoClicked());
    }
}
