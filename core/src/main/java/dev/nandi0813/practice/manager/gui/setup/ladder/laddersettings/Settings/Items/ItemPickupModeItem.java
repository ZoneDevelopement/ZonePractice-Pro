package dev.nandi0813.practice.manager.gui.setup.ladder.laddersettings.Settings.Items;

import dev.nandi0813.practice.manager.backend.GUIFile;
import dev.nandi0813.practice.manager.gui.setup.ladder.laddersettings.Settings.SettingItem;
import dev.nandi0813.practice.manager.gui.setup.ladder.laddersettings.Settings.SettingType;
import dev.nandi0813.practice.manager.gui.setup.ladder.laddersettings.Settings.SettingsGui;
import dev.nandi0813.practice.manager.ladder.abstraction.normal.NormalLadder;
import dev.nandi0813.practice.manager.ladder.enums.ItemPickupMode;
import org.bukkit.event.inventory.InventoryClickEvent;

public class ItemPickupModeItem extends SettingItem {

    public ItemPickupModeItem(SettingsGui settingsGui, NormalLadder ladder) {
        super(settingsGui, SettingType.ITEM_PICKUP, ladder);
    }

    @Override
    public void updateItemStack() {
        ItemPickupMode mode = ladder.getItemPickupMode();
        guiItem = GUIFile.getGuiItem("GUIS.SETUP.LADDER.SETTINGS.ICONS.ITEM-PICKUP." + mode.name());
        if (mode != ItemPickupMode.DISABLED) guiItem.setGlowing(true);
    }

    @Override
    public void clickEvent(InventoryClickEvent e) {
        ladder.setItemPickupMode(ladder.getItemPickupMode().next());
        build(true);
    }
}
