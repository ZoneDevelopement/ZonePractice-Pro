package dev.nandi0813.practice.manager.gui.setup.ladder.laddersettings.Settings.Items;

import dev.nandi0813.practice.manager.backend.GUIFile;
import dev.nandi0813.practice.manager.gui.setup.ladder.laddersettings.Settings.SettingItem;
import dev.nandi0813.practice.manager.gui.setup.ladder.laddersettings.Settings.SettingType;
import dev.nandi0813.practice.manager.gui.setup.ladder.laddersettings.Settings.SettingsGui;
import dev.nandi0813.practice.manager.ladder.abstraction.normal.NormalLadder;
import org.bukkit.event.inventory.InventoryClickEvent;

public class TntAutoIgniteItem extends SettingItem {

    public TntAutoIgniteItem(SettingsGui settingsGui, NormalLadder ladder) {
        super(settingsGui, SettingType.TNT_AUTO_IGNITE, ladder);
    }

    @Override
    public void updateItemStack() {
        String state = ladder.isTntAutoIgnite() ? "ENABLED" : "DISABLED";
        guiItem = GUIFile.getGuiItem("GUIS.SETUP.LADDER.SETTINGS.ICONS.TNT-AUTO-IGNITE." + state);
        if (ladder.isTntAutoIgnite()) guiItem.setGlowing(true);
    }

    @Override
    public void clickEvent(InventoryClickEvent e) {
        ladder.setTntAutoIgnite(!ladder.isTntAutoIgnite());
        build(true);
    }
}
