package dev.nandi0813.practice.manager.gui.setup.ladder.laddersettings.Settings.Items;

import dev.nandi0813.practice.manager.backend.GUIFile;
import dev.nandi0813.practice.manager.gui.setup.ladder.laddersettings.Settings.SettingItem;
import dev.nandi0813.practice.manager.gui.setup.ladder.laddersettings.Settings.SettingType;
import dev.nandi0813.practice.manager.gui.setup.ladder.laddersettings.Settings.SettingsGui;
import dev.nandi0813.practice.manager.ladder.abstraction.normal.NormalLadder;
import org.bukkit.event.inventory.InventoryClickEvent;

public class FireworkRocketCooldownItem extends SettingItem {

    public FireworkRocketCooldownItem(SettingsGui settingsGui, NormalLadder ladder) {
        super(settingsGui, SettingType.FIREWORK_ROCKET_COOLDOWN, ladder);
    }

    @Override
    public void updateItemStack() {
        guiItem = GUIFile.getGuiItem("GUIS.SETUP.LADDER.SETTINGS.ICONS.FIREWORK-ROCKET-COOLDOWN")
                .replace("%fireworkCooldown%", String.valueOf(ladder.getFireworkRocketCooldown()));
    }

    @Override
    public void clickEvent(InventoryClickEvent e) {
        double fireworkCooldown = ladder.getFireworkRocketCooldown();

        if (e.getClick().isLeftClick() && fireworkCooldown > 0)
            ladder.setFireworkRocketCooldown(fireworkCooldown - 0.5);
        else if (e.getClick().isRightClick() && fireworkCooldown < 30)
            ladder.setFireworkRocketCooldown(fireworkCooldown + 0.5);

        build(true);
    }
}
