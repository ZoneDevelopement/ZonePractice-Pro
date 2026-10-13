package dev.nandi0813.practice.manager.gui.setup.ladder.laddersettings.Settings.Items;

import dev.nandi0813.practice.manager.backend.GUIFile;
import dev.nandi0813.practice.manager.gui.setup.ladder.laddersettings.Settings.SettingItem;
import dev.nandi0813.practice.manager.gui.setup.ladder.laddersettings.Settings.SettingType;
import dev.nandi0813.practice.manager.gui.setup.ladder.laddersettings.Settings.SettingsGui;
import dev.nandi0813.practice.manager.ladder.abstraction.normal.NormalLadder;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import org.bukkit.event.inventory.InventoryClickEvent;

public class ToggleSettingItem extends SettingItem {

    private final String iconKey;
    private final BooleanSupplier getter;
    private final Consumer<Boolean> setter;
    private boolean glowWhenEnabled = false;
    private Runnable onChange;

    public ToggleSettingItem(
            SettingsGui settingsGui,
            NormalLadder ladder,
            SettingType settingType,
            String iconKey,
            BooleanSupplier getter,
            Consumer<Boolean> setter) {
        super(settingsGui, settingType, ladder);
        this.iconKey = iconKey;
        this.getter = getter;
        this.setter = setter;
    }

    public ToggleSettingItem glowing() {
        this.glowWhenEnabled = true;
        return this;
    }

    public ToggleSettingItem onChange(Runnable onChange) {
        this.onChange = onChange;
        return this;
    }

    @Override
    public void updateItemStack() {
        boolean enabled = getter.getAsBoolean();
        guiItem = GUIFile.getGuiItem(
                "GUIS.SETUP.LADDER.SETTINGS.ICONS." + iconKey + (enabled ? ".ENABLED" : ".DISABLED"));
        if (enabled && glowWhenEnabled) guiItem.setGlowing(true);
    }

    @Override
    public void clickEvent(InventoryClickEvent e) {
        setter.accept(!getter.getAsBoolean());
        if (onChange != null) onChange.run();
        build(true);
    }
}
