package dev.nandi0813.practice.manager.gui.setup.ladder.laddersettings.Settings.Items;

import dev.nandi0813.practice.manager.backend.GUIFile;
import dev.nandi0813.practice.manager.gui.setup.ladder.laddersettings.Settings.SettingItem;
import dev.nandi0813.practice.manager.gui.setup.ladder.laddersettings.Settings.SettingType;
import dev.nandi0813.practice.manager.gui.setup.ladder.laddersettings.Settings.SettingsGui;
import dev.nandi0813.practice.manager.ladder.abstraction.normal.NormalLadder;
import java.util.function.DoubleConsumer;
import java.util.function.DoubleFunction;
import java.util.function.DoubleSupplier;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;
import org.bukkit.event.inventory.InventoryClickEvent;

public class NumericSettingItem extends SettingItem {

    private final String iconKey;
    private final String placeholder;
    private final DoubleSupplier getter;
    private final DoubleConsumer setter;
    private final double min;
    private final double max;
    private final double step;
    private DoubleFunction<String> formatter;
    private boolean rebuildMenu = false;

    private NumericSettingItem(
            SettingsGui settingsGui,
            NormalLadder ladder,
            SettingType settingType,
            String iconKey,
            String placeholder,
            DoubleSupplier getter,
            DoubleConsumer setter,
            double min,
            double max,
            double step,
            DoubleFunction<String> formatter) {
        super(settingsGui, settingType, ladder);
        this.iconKey = iconKey;
        this.placeholder = placeholder;
        this.getter = getter;
        this.setter = setter;
        this.min = min;
        this.max = max;
        this.step = step;
        this.formatter = formatter;
    }

    public static NumericSettingItem ofInt(
            SettingsGui settingsGui,
            NormalLadder ladder,
            SettingType settingType,
            String iconKey,
            String placeholder,
            IntSupplier getter,
            IntConsumer setter,
            int min,
            int max,
            int step) {
        return new NumericSettingItem(
                settingsGui,
                ladder,
                settingType,
                iconKey,
                placeholder,
                getter::getAsInt,
                value -> setter.accept((int) Math.round(value)),
                min,
                max,
                step,
                value -> String.valueOf((int) Math.round(value)));
    }

    public static NumericSettingItem ofDouble(
            SettingsGui settingsGui,
            NormalLadder ladder,
            SettingType settingType,
            String iconKey,
            String placeholder,
            DoubleSupplier getter,
            DoubleConsumer setter,
            double min,
            double max,
            double step) {
        return new NumericSettingItem(
                settingsGui,
                ladder,
                settingType,
                iconKey,
                placeholder,
                getter,
                setter,
                min,
                max,
                step,
                String::valueOf);
    }

    public NumericSettingItem withFormatter(DoubleFunction<String> formatter) {
        this.formatter = formatter;
        return this;
    }

    /** Rebuilds the whole settings menu after a change instead of only this item. */
    public NumericSettingItem rebuildingMenu() {
        this.rebuildMenu = true;
        return this;
    }

    @Override
    public void updateItemStack() {
        guiItem = GUIFile.getGuiItem("GUIS.SETUP.LADDER.SETTINGS.ICONS." + iconKey)
                .replace(placeholder, formatter.apply(getter.getAsDouble()));
    }

    @Override
    public void clickEvent(InventoryClickEvent e) {
        int direction = e.getClick().isLeftClick() ? -1 : (e.getClick().isRightClick() ? 1 : 0);
        if (direction != 0) {
            double next = Math.round((getter.getAsDouble() + direction * step) * 100) / 100.0;
            setter.accept(Math.clamp(next, min, max));
        }

        if (rebuildMenu) settingsGui.build();
        else build(true);
    }
}
